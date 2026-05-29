package com.example.codereview.github;

import java.util.List;

public record GitHubPullRequestSummary(
        String owner,
        String repo,
        int number,
        String title,
        String author,
        String state,
        String baseBranch,
        String headBranch,
        String htmlUrl,
        int changedFiles,
        List<GitHubPullRequestFile> files
) {
}
