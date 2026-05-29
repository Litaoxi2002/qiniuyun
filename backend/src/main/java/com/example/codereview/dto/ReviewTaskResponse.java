package com.example.codereview.dto;

import com.example.codereview.domain.ReviewTask;
import com.example.codereview.domain.ReviewTaskStatus;

public record ReviewTaskResponse(
        String taskId,
        String prUrl,
        ReviewTaskStatus status
) {
    public static ReviewTaskResponse from(ReviewTask reviewTask) {
        return new ReviewTaskResponse(
                reviewTask.taskId(),
                reviewTask.prUrl(),
                reviewTask.status()
        );
    }
}
