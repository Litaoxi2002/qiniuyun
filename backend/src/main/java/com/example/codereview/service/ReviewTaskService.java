package com.example.codereview.service;

import com.example.codereview.domain.ReviewTask;
import com.example.codereview.domain.ReviewTaskStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ReviewTaskService {

    private final Map<String, ReviewTask> tasks = new ConcurrentHashMap<>();

    public ReviewTask createTask(String prUrl) {
        Instant now = Instant.now();
        ReviewTask reviewTask = new ReviewTask(
                UUID.randomUUID().toString(),
                prUrl,
                ReviewTaskStatus.PENDING,
                now,
                now
        );
        tasks.put(reviewTask.taskId(), reviewTask);
        return reviewTask;
    }

    public Optional<ReviewTask> getTask(String taskId) {
        return Optional.ofNullable(tasks.get(taskId));
    }
}
