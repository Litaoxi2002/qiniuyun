package com.example.codereview.ai;

import com.example.codereview.github.GitHubPullRequestFile;
import com.example.codereview.github.GitHubPullRequestSummary;

import java.util.List;

public class MockAiReviewService implements AiReviewService {

    @Override
    public ReviewResult review(GitHubPullRequestSummary pullRequestSummary) {
        int additions = pullRequestSummary.files().stream()
                .mapToInt(GitHubPullRequestFile::additions)
                .sum();
        int deletions = pullRequestSummary.files().stream()
                .mapToInt(GitHubPullRequestFile::deletions)
                .sum();
        int changedFiles = pullRequestSummary.changedFiles() > 0
                ? pullRequestSummary.changedFiles()
                : pullRequestSummary.files().size();
        String primaryFilename = pullRequestSummary.files().stream()
                .map(GitHubPullRequestFile::filename)
                .filter(filename -> filename.contains("/src/main/"))
                .findFirst()
                .orElseGet(() -> pullRequestSummary.files().stream()
                        .map(GitHubPullRequestFile::filename)
                        .findFirst()
                        .orElse("unknown"));

        return new ReviewResult(
                "PR \"" + pullRequestSummary.title() + "\" changes " + changedFiles
                        + " files with " + additions + " additions and " + formatDeletionCount(deletions) + ".",
                RiskLevel.HIGH,
                List.of(new ReviewIssue(
                        "Controller contract change needs downstream verification",
                        RiskLevel.HIGH,
                        primaryFilename,
                        "The API response shape changed in production code.",
                        "The PR modifies controller logic and related tests, which can affect frontend parsing and existing integrations.",
                        "Validate response compatibility and add assertions for the new fields in end-to-end flows."
                )),
                pullRequestSummary.files().stream()
                        .map(GitHubPullRequestFile::filename)
                        .toList(),
                List.of(new ReviewComment(
                        primaryFilename,
                        "Please verify that clients consuming /api/reviews can handle the new response fields and nullable patch content."
                ))
        );
    }

    private String formatDeletionCount(int deletions) {
        return deletions == 1 ? "1 deletion" : deletions + " deletions";
    }
}
