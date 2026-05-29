package com.example.codereview.domain;

import java.time.Instant;

public record ReviewTask(
        String taskId,
        String prUrl,
        ReviewTaskStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
