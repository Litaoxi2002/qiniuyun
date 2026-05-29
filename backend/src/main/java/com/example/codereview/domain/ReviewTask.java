package com.example.codereview.domain;

import com.example.codereview.ai.ReviewResult;
import com.example.codereview.github.GitHubPullRequestSummary;

import java.time.Instant;

public record ReviewTask(
        String taskId,
        String prUrl,
        ReviewTaskStatus status,
        Instant createdAt,
        Instant updatedAt,
        GitHubPullRequestSummary pullRequest,
        ReviewResult reviewResult,
        String errorMessage
) {
}
