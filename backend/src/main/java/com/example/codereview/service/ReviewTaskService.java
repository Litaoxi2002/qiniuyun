package com.example.codereview.service;

import com.example.codereview.ai.AiReviewService;
import com.example.codereview.ai.ReviewResult;
import com.example.codereview.domain.ReviewTask;
import com.example.codereview.domain.ReviewTaskStatus;
import com.example.codereview.github.GitHubPullRequestClient;
import com.example.codereview.github.GitHubPullRequestForbiddenException;
import com.example.codereview.github.GitHubPullRequestNetworkException;
import com.example.codereview.github.GitHubPullRequestNotFoundException;
import com.example.codereview.github.GitHubPullRequestSummary;
import com.example.codereview.github.GitHubPullRequestUnauthorizedException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ReviewTaskService {

    private final AiReviewService aiReviewService;
    private final GitHubPullRequestClient gitHubPullRequestClient;
    private final Map<String, ReviewTask> tasks = new ConcurrentHashMap<>();

    public ReviewTaskService(AiReviewService aiReviewService, GitHubPullRequestClient gitHubPullRequestClient) {
        this.aiReviewService = aiReviewService;
        this.gitHubPullRequestClient = gitHubPullRequestClient;
    }

    public ReviewTask createTask(String prUrl) {
        Instant now = Instant.now();
        String taskId = UUID.randomUUID().toString();
        ReviewTask pendingTask = new ReviewTask(
                taskId,
                prUrl,
                ReviewTaskStatus.PENDING,
                now,
                now,
                null,
                null,
                null
        );
        tasks.put(taskId, pendingTask);

        GitHubPullRequestSummary pullRequestSummary;
        try {
            pullRequestSummary = gitHubPullRequestClient.fetchPullRequest(prUrl);
        } catch (GitHubPullRequestNotFoundException
                 | GitHubPullRequestUnauthorizedException
                 | GitHubPullRequestForbiddenException
                 | GitHubPullRequestNetworkException exception) {
            ReviewTask failedTask = new ReviewTask(
                    taskId,
                    prUrl,
                    ReviewTaskStatus.FAILED,
                    now,
                    Instant.now(),
                    null,
                    null,
                    exception.getMessage()
            );
            tasks.put(taskId, failedTask);
            return failedTask;
        }

        try {
            ReviewResult reviewResult = aiReviewService.review(pullRequestSummary);
            ReviewTask reviewTask = new ReviewTask(
                    taskId,
                    prUrl,
                    ReviewTaskStatus.SUCCESS,
                    now,
                    Instant.now(),
                    pullRequestSummary,
                    reviewResult,
                    null
            );
            tasks.put(taskId, reviewTask);
            return reviewTask;
        } catch (RuntimeException exception) {
            ReviewTask failedTask = new ReviewTask(
                    taskId,
                    prUrl,
                    ReviewTaskStatus.FAILED,
                    now,
                    Instant.now(),
                    pullRequestSummary,
                    null,
                    exception.getMessage() == null || exception.getMessage().isBlank()
                            ? "AI review generation failed"
                            : exception.getMessage()
            );
            tasks.put(taskId, failedTask);
            return failedTask;
        }
    }

    public Optional<ReviewTask> getTask(String taskId) {
        return Optional.ofNullable(tasks.get(taskId));
    }
}
