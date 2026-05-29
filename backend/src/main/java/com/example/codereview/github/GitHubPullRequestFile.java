package com.example.codereview.github;

public record GitHubPullRequestFile(
        String filename,
        String status,
        int additions,
        int deletions,
        int changes,
        String patch
) {
}
