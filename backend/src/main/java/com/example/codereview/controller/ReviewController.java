package com.example.codereview.controller;

import com.example.codereview.dto.CreateReviewRequest;
import com.example.codereview.dto.ErrorResponse;
import com.example.codereview.dto.ReviewTaskResponse;
import com.example.codereview.github.GitHubPullRequestApiException;
import com.example.codereview.github.GitHubPullRequestNotFoundException;
import com.example.codereview.service.ReviewTaskService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewTaskService reviewTaskService;

    public ReviewController(ReviewTaskService reviewTaskService) {
        this.reviewTaskService = reviewTaskService;
    }

    @PostMapping
    public ResponseEntity<?> createReviewTask(@RequestBody CreateReviewRequest request) {
        if (request == null || request.prUrl() == null || request.prUrl().isBlank()) {
            return ResponseEntity.badRequest()
                    .body(new ErrorResponse("prUrl must not be blank"));
        }

        try {
            return ResponseEntity.ok(
                    ReviewTaskResponse.from(reviewTaskService.createTask(request.prUrl()))
            );
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest()
                    .body(new ErrorResponse(exception.getMessage()));
        } catch (GitHubPullRequestNotFoundException exception) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse(exception.getMessage()));
        } catch (GitHubPullRequestApiException exception) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body(new ErrorResponse(exception.getMessage()));
        }
    }

    @GetMapping("/{taskId}")
    public ResponseEntity<?> getReviewTask(@PathVariable String taskId) {
        return reviewTaskService.getTask(taskId)
                .<ResponseEntity<?>>map(task -> ResponseEntity.ok(ReviewTaskResponse.from(task)))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ErrorResponse("Review task not found")));
    }
}
