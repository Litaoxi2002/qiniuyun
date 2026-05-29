package com.example.codereview.dto;

import com.example.codereview.ai.ReviewResult;
import com.example.codereview.domain.ReviewTask;
import com.example.codereview.domain.ReviewTaskStatus;
import com.example.codereview.github.GitHubPullRequestSummary;

public record ReviewTaskResponse(
        String taskId,
        String prUrl,
        ReviewTaskStatus status,
        GitHubPullRequestSummary pullRequest,
        ReviewResult reviewResult,
        String errorMessage
) {
    public static ReviewTaskResponse from(ReviewTask reviewTask) {
        return new ReviewTaskResponse(
                reviewTask.taskId(),
                reviewTask.prUrl(),
                reviewTask.status(),
                reviewTask.pullRequest(),
                reviewTask.reviewResult(),
                reviewTask.errorMessage()
        );
    }
}
