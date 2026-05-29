package com.example.codereview.ai;

import com.example.codereview.github.GitHubPullRequestSummary;

public interface AiReviewService {

    ReviewResult review(GitHubPullRequestSummary pullRequestSummary);
}
