package com.example.codereview;

import com.example.codereview.github.GitHubPullRequestClient;
import com.example.codereview.github.GitHubPullRequestForbiddenException;
import com.example.codereview.github.GitHubPullRequestNetworkException;
import com.example.codereview.github.GitHubPullRequestNotFoundException;
import com.example.codereview.github.GitHubPullRequestSummary;
import com.example.codereview.github.GitHubPullRequestUnauthorizedException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ReviewControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GitHubPullRequestClient gitHubPullRequestClient;

    @Test
    void shouldCreateReviewTask() throws Exception {
        when(gitHubPullRequestClient.fetchPullRequest("https://github.com/octocat/Hello-World/pull/1347"))
                .thenReturn(samplePullRequestSummaryWithFiles());

        mockMvc.perform(post("/api/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "prUrl": "https://github.com/octocat/Hello-World/pull/1347"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/json"))
                .andExpect(jsonPath("$.taskId").isString())
                .andExpect(jsonPath("$.prUrl").value("https://github.com/octocat/Hello-World/pull/1347"))
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.pullRequest.owner").value("octocat"))
                .andExpect(jsonPath("$.pullRequest.repo").value("Hello-World"))
                .andExpect(jsonPath("$.pullRequest.number").value(1347))
                .andExpect(jsonPath("$.pullRequest.title").value("Improve pull request coverage"))
                .andExpect(jsonPath("$.pullRequest.changedFiles").value(2))
                .andExpect(jsonPath("$.pullRequest.files[0].filename").value("backend/src/main/java/com/example/codereview/controller/ReviewController.java"))
                .andExpect(jsonPath("$.pullRequest.files[0].status").value("modified"))
                .andExpect(jsonPath("$.pullRequest.files[0].patch").value("@@ -28,6 +28,16 @@ public class ReviewController {"))
                .andExpect(jsonPath("$.reviewResult.summary").value("PR \"Improve pull request coverage\" changes 2 files with 32 additions and 1 deletion."))
                .andExpect(jsonPath("$.reviewResult.overallRiskLevel").value("HIGH"))
                .andExpect(jsonPath("$.reviewResult.highRiskIssues[0].title").value("Controller contract change needs downstream verification"))
                .andExpect(jsonPath("$.reviewResult.highRiskIssues[0].filename").value("backend/src/main/java/com/example/codereview/controller/ReviewController.java"))
                .andExpect(jsonPath("$.reviewResult.highRiskIssues[0].problem").value("The API response shape changed in production code."))
                .andExpect(jsonPath("$.reviewResult.highRiskIssues[0].reason").value("The PR modifies controller logic and related tests, which can affect frontend parsing and existing integrations."))
                .andExpect(jsonPath("$.reviewResult.highRiskIssues[0].suggestion").value("Validate response compatibility and add assertions for the new fields in end-to-end flows."))
                .andExpect(jsonPath("$.reviewResult.affectedFiles[0]").value("backend/src/main/java/com/example/codereview/controller/ReviewController.java"))
                .andExpect(jsonPath("$.reviewResult.affectedFiles[1]").value("backend/src/test/java/com/example/codereview/ReviewControllerTest.java"))
                .andExpect(jsonPath("$.reviewResult.reviewComments[0].filename").value("backend/src/main/java/com/example/codereview/controller/ReviewController.java"))
                .andExpect(jsonPath("$.reviewResult.reviewComments[0].body").value("Please verify that clients consuming /api/reviews can handle the new response fields and nullable patch content."));
    }

    @Test
    void shouldReturnCreatedReviewTaskById() throws Exception {
        when(gitHubPullRequestClient.fetchPullRequest("https://github.com/octocat/Hello-World/pull/1347"))
                .thenReturn(samplePullRequestSummaryWithFiles());

        String response = mockMvc.perform(post("/api/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "prUrl": "https://github.com/octocat/Hello-World/pull/1347"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String taskId = response.replaceAll(".*\"taskId\":\"([^\"]+)\".*", "$1");

        mockMvc.perform(get("/api/reviews/{taskId}", taskId))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/json"))
                .andExpect(jsonPath("$.taskId").value(taskId))
                .andExpect(jsonPath("$.prUrl").value("https://github.com/octocat/Hello-World/pull/1347"))
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.pullRequest.owner").value("octocat"))
                .andExpect(jsonPath("$.pullRequest.repo").value("Hello-World"))
                .andExpect(jsonPath("$.pullRequest.number").value(1347))
                .andExpect(jsonPath("$.pullRequest.changedFiles").value(2))
                .andExpect(jsonPath("$.pullRequest.files[1].filename").value("backend/src/test/java/com/example/codereview/ReviewControllerTest.java"))
                .andExpect(jsonPath("$.reviewResult.summary").value("PR \"Improve pull request coverage\" changes 2 files with 32 additions and 1 deletion."))
                .andExpect(jsonPath("$.reviewResult.overallRiskLevel").value("HIGH"));
    }

    @Test
    void shouldReturnNotFoundForUnknownReviewTask() throws Exception {
        mockMvc.perform(get("/api/reviews/{taskId}", "missing-task"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType("application/json"))
                .andExpect(jsonPath("$.message").value("Review task not found"));
    }

    @Test
    void shouldRejectBlankPrUrlWhenCreatingReviewTask() throws Exception {
        mockMvc.perform(post("/api/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "prUrl": "   "
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType("application/json"))
                .andExpect(jsonPath("$.message").value("prUrl must not be blank"));
    }

    @Test
    void shouldRejectUnsupportedPullRequestUrl() throws Exception {
        when(gitHubPullRequestClient.fetchPullRequest("https://gitee.com/example/repo/pull/1"))
                .thenThrow(new IllegalArgumentException("Only GitHub pull request URLs are supported"));

        mockMvc.perform(post("/api/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "prUrl": "https://gitee.com/example/repo/pull/1"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType("application/json"))
                .andExpect(jsonPath("$.message").value("Only GitHub pull request URLs are supported"));
    }

    @Test
    void shouldReturnNotFoundWhenGitHubPullRequestDoesNotExist() throws Exception {
        when(gitHubPullRequestClient.fetchPullRequest("https://github.com/octocat/Hello-World/pull/9999"))
                .thenThrow(new GitHubPullRequestNotFoundException("GitHub pull request not found"));

        String response = mockMvc.perform(post("/api/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "prUrl": "https://github.com/octocat/Hello-World/pull/9999"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/json"))
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.errorMessage").value("GitHub pull request not found"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String taskId = response.replaceAll(".*\"taskId\":\"([^\"]+)\".*", "$1");

        mockMvc.perform(get("/api/reviews/{taskId}", taskId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taskId").value(taskId))
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.errorMessage").value("GitHub pull request not found"));
    }

    @Test
    void shouldReturnFailedTaskWhenGitHubTokenIsInvalid() throws Exception {
        when(gitHubPullRequestClient.fetchPullRequest("https://github.com/octocat/Hello-World/pull/1347"))
                .thenThrow(new GitHubPullRequestUnauthorizedException("GitHub token is invalid or missing required access"));

        mockMvc.perform(post("/api/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "prUrl": "https://github.com/octocat/Hello-World/pull/1347"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.errorMessage").value("GitHub token is invalid or missing required access"));
    }

    @Test
    void shouldReturnFailedTaskWhenGitHubAccessIsForbidden() throws Exception {
        when(gitHubPullRequestClient.fetchPullRequest("https://github.com/octocat/Hello-World/pull/1347"))
                .thenThrow(new GitHubPullRequestForbiddenException("GitHub API access was forbidden or rate limited"));

        mockMvc.perform(post("/api/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "prUrl": "https://github.com/octocat/Hello-World/pull/1347"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.errorMessage").value("GitHub API access was forbidden or rate limited"));
    }

    @Test
    void shouldReturnFailedTaskWhenGitHubApiIsUnavailable() throws Exception {
        when(gitHubPullRequestClient.fetchPullRequest("https://github.com/octocat/Hello-World/pull/1347"))
                .thenThrow(new GitHubPullRequestNetworkException("GitHub API request failed due to a network error"));

        mockMvc.perform(post("/api/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "prUrl": "https://github.com/octocat/Hello-World/pull/1347"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.errorMessage").value("GitHub API request failed due to a network error"));
    }

    private GitHubPullRequestSummary samplePullRequestSummaryWithFiles() {
        return new GitHubPullRequestSummary(
                "octocat",
                "Hello-World",
                1347,
                "Improve pull request coverage",
                "monalisa",
                "open",
                "main",
                "feature/review-task",
                "https://github.com/octocat/Hello-World/pull/1347",
                2,
                java.util.List.of(
                        new com.example.codereview.github.GitHubPullRequestFile(
                                "backend/src/main/java/com/example/codereview/controller/ReviewController.java",
                                "modified",
                                10,
                                0,
                                10,
                                "@@ -28,6 +28,16 @@ public class ReviewController {"
                        ),
                        new com.example.codereview.github.GitHubPullRequestFile(
                                "backend/src/test/java/com/example/codereview/ReviewControllerTest.java",
                                "modified",
                                22,
                                1,
                                23,
                                "@@ -100,6 +140,41 @@ class ReviewControllerTest {"
                        )
                )
        );
    }
}
