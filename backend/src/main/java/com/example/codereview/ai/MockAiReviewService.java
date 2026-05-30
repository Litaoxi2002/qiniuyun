package com.example.codereview.ai;

import com.example.codereview.github.GitHubPullRequestFile;
import com.example.codereview.github.GitHubPullRequestSummary;

import java.util.ArrayList;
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
        MockReviewPattern pattern = selectPattern(pullRequestSummary.files());
        String primaryFilename = selectPrimaryFilename(pullRequestSummary.files(), pattern);

        return new ReviewResult(
                "PR \"" + pullRequestSummary.title() + "\" changes " + changedFiles
                        + " files with " + additions + " additions and " + formatDeletionCount(deletions) + ".",
                pattern.riskLevel(),
                buildIssues(pullRequestSummary.files(), pattern, primaryFilename),
                pullRequestSummary.files().stream()
                        .map(GitHubPullRequestFile::filename)
                        .toList(),
                buildComments(pullRequestSummary.files(), pattern, primaryFilename)
        );
    }

    private List<ReviewIssue> buildIssues(
            List<GitHubPullRequestFile> files,
            MockReviewPattern pattern,
            String primaryFilename
    ) {
        List<ReviewIssue> issues = new ArrayList<>();
        issues.add(new ReviewIssue(
                pattern.title(),
                pattern.riskLevel(),
                primaryFilename,
                pattern.problem(),
                pattern.reason(),
                pattern.suggestion()
        ));

        files.stream()
                .map(GitHubPullRequestFile::filename)
                .filter(filename -> !filename.equals(primaryFilename))
                .findFirst()
                .ifPresent(filename -> issues.add(new ReviewIssue(
                        "Secondary file change still needs consistency review",
                        RiskLevel.MEDIUM,
                        filename,
                        "Related supporting files changed alongside the primary review focus.",
                        "The PR spans more than one file, so regressions can come from helper code, styling, or linked tests drifting away from the main behavior change.",
                        "Check this secondary file against the primary change and confirm naming, state handling, and related assertions still match."
                )));

        files.stream()
                .filter(file -> file.patch() == null || file.patch().isBlank())
                .findFirst()
                .ifPresent(file -> issues.add(new ReviewIssue(
                        "Diff patch unavailable requires manual verification",
                        RiskLevel.MEDIUM,
                        file.filename(),
                        "The GitHub API did not return inline patch content for this file.",
                        "Without patch details, the structured review can summarize risk but cannot inspect the exact changed lines from the API response.",
                        "Open the original PR diff for this file and manually verify the full change before making the final review decision."
                )));

        return issues;
    }

    private List<ReviewComment> buildComments(
            List<GitHubPullRequestFile> files,
            MockReviewPattern pattern,
            String primaryFilename
    ) {
        List<ReviewComment> comments = new ArrayList<>();
        comments.add(new ReviewComment(
                primaryFilename,
                pattern.comment()
        ));

        files.stream()
                .map(GitHubPullRequestFile::filename)
                .filter(filename -> !filename.equals(primaryFilename))
                .findFirst()
                .ifPresent(filename -> comments.add(new ReviewComment(
                        filename,
                        "Please compare this secondary file with the main change and confirm styles, states, or helper logic still stay consistent."
                )));

        files.stream()
                .filter(file -> file.patch() == null || file.patch().isBlank())
                .findFirst()
                .ifPresent(file -> comments.add(new ReviewComment(
                        file.filename(),
                        "Patch 内容当前不可用，请在 GitHub 原始 PR 页面中补查完整文件差异后再决定是否放行。"
                )));

        return comments;
    }

    private MockReviewPattern selectPattern(List<GitHubPullRequestFile> files) {
        if (files.stream().map(GitHubPullRequestFile::filename).anyMatch(this::isFrontendFile)) {
            return new MockReviewPattern(
                    RiskLevel.HIGH,
                    "Frontend interaction changes need UI regression checks",
                    "User-facing frontend code changed.",
                    "The PR modifies frontend views or components, which can affect rendering, interaction flows, and risk presentation.",
                    "Verify key user flows on desktop and mobile, and add or update component-level assertions for the changed states.",
                    "Please verify the updated frontend flow against the expected review states and confirm the UI still handles high-risk items clearly."
            );
        }
        if (files.stream().map(GitHubPullRequestFile::filename).anyMatch(this::isControllerFile)) {
            return new MockReviewPattern(
                    RiskLevel.HIGH,
                    "Controller contract change needs downstream verification",
                    "The API response shape changed in production code.",
                    "The PR modifies controller logic and related tests, which can affect frontend parsing and existing integrations.",
                    "Validate response compatibility and add assertions for the new fields in end-to-end flows.",
                    "Please verify that clients consuming /api/reviews can handle the new response fields and nullable patch content."
            );
        }
        if (files.stream().map(GitHubPullRequestFile::filename).allMatch(this::isTestFile)) {
            return new MockReviewPattern(
                    RiskLevel.MEDIUM,
                    "Test-only changes need scenario coverage review",
                    "Only test assets changed in this PR.",
                    "The PR updates automated coverage without changing runtime code, so the main risk is gaps between tests and real user scenarios.",
                    "Confirm the updated tests reflect the intended behavior and still protect the highest-risk execution paths.",
                    "Please confirm the revised tests cover the intended regression scenario rather than only the current implementation details."
            );
        }
        if (files.stream().map(GitHubPullRequestFile::filename).allMatch(this::isDocumentationFile)) {
            return new MockReviewPattern(
                    RiskLevel.LOW,
                    "Documentation updates need consistency verification",
                    "Project documentation changed.",
                    "The PR modifies docs or markdown assets, which can drift from the actual implementation if not checked against the current codebase.",
                    "Verify commands, dependencies, and feature descriptions still match the repository state.",
                    "Please confirm the updated documentation matches the current setup and runtime behavior."
            );
        }
        return new MockReviewPattern(
                RiskLevel.HIGH,
                "Backend runtime changes need integration verification",
                "Runtime backend code changed.",
                "The PR modifies backend application code, which can affect service logic, data flow, or API behavior even if the public contract looks stable.",
                "Validate the impacted runtime path with focused integration checks and confirm dependent consumers still behave as expected.",
                "Please verify the affected backend flow with an integration-oriented check and confirm downstream consumers still receive the expected data."
        );
    }

    private String selectPrimaryFilename(List<GitHubPullRequestFile> files, MockReviewPattern pattern) {
        return files.stream()
                .map(GitHubPullRequestFile::filename)
                .filter(filename -> matchesPattern(filename, pattern))
                .findFirst()
                .orElseGet(() -> files.stream()
                        .map(GitHubPullRequestFile::filename)
                        .filter(filename -> filename.contains("/src/main/"))
                        .findFirst()
                        .orElseGet(() -> files.stream()
                                .map(GitHubPullRequestFile::filename)
                                .findFirst()
                                .orElse("unknown")));
    }

    private boolean matchesPattern(String filename, MockReviewPattern pattern) {
        if (pattern.title().equals("Frontend interaction changes need UI regression checks")) {
            return isFrontendFile(filename);
        }
        if (pattern.title().equals("Controller contract change needs downstream verification")) {
            return isControllerFile(filename);
        }
        if (pattern.title().equals("Test-only changes need scenario coverage review")) {
            return isTestFile(filename);
        }
        if (pattern.title().equals("Documentation updates need consistency verification")) {
            return isDocumentationFile(filename);
        }
        return filename.startsWith("backend/");
    }

    private boolean isFrontendFile(String filename) {
        return filename.startsWith("frontend/");
    }

    private boolean isControllerFile(String filename) {
        return filename.contains("/controller/") || filename.endsWith("Controller.java");
    }

    private boolean isTestFile(String filename) {
        return filename.contains("/src/test/") || filename.endsWith("Test.java");
    }

    private boolean isDocumentationFile(String filename) {
        return filename.startsWith("docs/") || filename.endsWith(".md");
    }

    private String formatDeletionCount(int deletions) {
        return deletions == 1 ? "1 deletion" : deletions + " deletions";
    }

    private record MockReviewPattern(
            RiskLevel riskLevel,
            String title,
            String problem,
            String reason,
            String suggestion,
            String comment
    ) {
    }
}
