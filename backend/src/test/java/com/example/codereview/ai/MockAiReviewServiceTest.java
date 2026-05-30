package com.example.codereview.ai;

import com.example.codereview.github.GitHubPullRequestFile;
import com.example.codereview.github.GitHubPullRequestSummary;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MockAiReviewServiceTest {

    private final MockAiReviewService mockAiReviewService = new MockAiReviewService();

    @Test
    void shouldGenerateFrontendSpecificMockReviewForFrontendChanges() {
        GitHubPullRequestSummary pullRequestSummary = new GitHubPullRequestSummary(
                "octocat",
                "Hello-World",
                2001,
                "Polish review result page",
                "monalisa",
                "open",
                "main",
                "feature/review-result-page",
                "https://github.com/octocat/Hello-World/pull/2001",
                2,
                List.of(
                        new GitHubPullRequestFile(
                                "frontend/src/views/ReviewResultView.vue",
                                "modified",
                                18,
                                4,
                                22,
                                "@@ -12,8 +12,22 @@"
                        ),
                        new GitHubPullRequestFile(
                                "frontend/src/components/RiskSummaryCard.vue",
                                "added",
                                40,
                                0,
                                40,
                                "@@ -0,0 +1,40 @@"
                        )
                )
        );

        ReviewResult reviewResult = mockAiReviewService.review(pullRequestSummary);

        assertThat(reviewResult.summary())
                .isEqualTo("PR \"Polish review result page\" changes 2 files with 58 additions and 4 deletions.");
        assertThat(reviewResult.overallRiskLevel()).isEqualTo(RiskLevel.HIGH);
        assertThat(reviewResult.highRiskIssues()).hasSize(2);
        assertThat(reviewResult.highRiskIssues().get(0).title())
                .isEqualTo("Frontend interaction changes need UI regression checks");
        assertThat(reviewResult.highRiskIssues().get(0).filename())
                .isEqualTo("frontend/src/views/ReviewResultView.vue");
        assertThat(reviewResult.highRiskIssues().get(0).problem())
                .isEqualTo("User-facing frontend code changed.");
        assertThat(reviewResult.highRiskIssues().get(0).reason())
                .isEqualTo("The PR modifies frontend views or components, which can affect rendering, interaction flows, and risk presentation.");
        assertThat(reviewResult.highRiskIssues().get(0).suggestion())
                .isEqualTo("Verify key user flows on desktop and mobile, and add or update component-level assertions for the changed states.");
        assertThat(reviewResult.highRiskIssues().get(1).title())
                .isEqualTo("Secondary file change still needs consistency review");
        assertThat(reviewResult.highRiskIssues().get(1).filename())
                .isEqualTo("frontend/src/components/RiskSummaryCard.vue");
        assertThat(reviewResult.reviewComments()).hasSize(2);
        assertThat(reviewResult.reviewComments().get(0).filename())
                .isEqualTo("frontend/src/views/ReviewResultView.vue");
        assertThat(reviewResult.reviewComments().get(0).body())
                .isEqualTo("Please verify the updated frontend flow against the expected review states and confirm the UI still handles high-risk items clearly.");
        assertThat(reviewResult.reviewComments().get(1).filename())
                .isEqualTo("frontend/src/components/RiskSummaryCard.vue");
        assertThat(reviewResult.reviewComments().get(1).body())
                .isEqualTo("Please compare this secondary file with the main change and confirm styles, states, or helper logic still stay consistent.");
    }

    @Test
    void shouldGenerateAdditionalReviewContextWhenPatchIsUnavailable() {
        GitHubPullRequestSummary pullRequestSummary = new GitHubPullRequestSummary(
                "octocat",
                "Hello-World",
                9627,
                "add login feature",
                "monalisa",
                "open",
                "main",
                "feature/login",
                "https://github.com/octocat/Hello-World/pull/9627",
                1,
                List.of(
                        new GitHubPullRequestFile(
                                "login.txt",
                                "added",
                                0,
                                0,
                                0,
                                null
                        )
                )
        );

        ReviewResult reviewResult = mockAiReviewService.review(pullRequestSummary);

        assertThat(reviewResult.highRiskIssues()).hasSize(2);
        assertThat(reviewResult.highRiskIssues().get(1).title())
                .isEqualTo("Diff patch unavailable requires manual verification");
        assertThat(reviewResult.highRiskIssues().get(1).filename())
                .isEqualTo("login.txt");
        assertThat(reviewResult.reviewComments()).hasSize(2);
        assertThat(reviewResult.reviewComments().get(1).filename())
                .isEqualTo("login.txt");
        assertThat(reviewResult.reviewComments().get(1).body())
                .isEqualTo("Patch 内容当前不可用，请在 GitHub 原始 PR 页面中补查完整文件差异后再决定是否放行。");
    }
}
