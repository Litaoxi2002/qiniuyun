package com.example.codereview.github;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;

class GitHubPullRequestClientTest {

    private MockRestServiceServer mockServer;
    private GitHubPullRequestClient gitHubPullRequestClient;

    @BeforeEach
    void setUp() {
        RestClient.Builder restClientBuilder = RestClient.builder();
        mockServer = MockRestServiceServer.bindTo(restClientBuilder).build();
        gitHubPullRequestClient = new GitHubPullRequestClient(restClientBuilder, "https://api.github.com", "");
    }

    @Test
    void shouldFetchBasicPullRequestInfoFromGitHubApi() {
        mockServer.expect(requestTo("https://api.github.com/repos/octocat/Hello-World/pulls/1347"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.ACCEPT, "application/vnd.github+json"))
                .andRespond(withSuccess("""
                        {
                          "number": 1347,
                          "title": "Improve pull request coverage",
                          "state": "open",
                          "html_url": "https://github.com/octocat/Hello-World/pull/1347",
                          "user": {
                            "login": "monalisa"
                          },
                          "base": {
                            "ref": "main"
                          },
                          "head": {
                            "ref": "feature/review-task"
                          }
                        }
                        """, MediaType.APPLICATION_JSON));
        mockServer.expect(requestTo("https://api.github.com/repos/octocat/Hello-World/pulls/1347/files?per_page=100&page=1"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        [
                          {
                            "filename": "backend/src/main/java/com/example/codereview/controller/ReviewController.java",
                            "status": "modified",
                            "additions": 10,
                            "deletions": 0,
                            "changes": 10,
                            "patch": "@@ -28,6 +28,16 @@ public class ReviewController {"
                          },
                          {
                            "filename": "backend/src/test/java/com/example/codereview/ReviewControllerTest.java",
                            "status": "modified",
                            "additions": 22,
                            "deletions": 1,
                            "changes": 23,
                            "patch": "@@ -100,6 +140,41 @@ class ReviewControllerTest {"
                          }
                        ]
                        """, MediaType.APPLICATION_JSON));
        mockServer.expect(requestTo("https://api.github.com/repos/octocat/Hello-World/pulls/1347/files?per_page=100&page=2"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        GitHubPullRequestSummary summary = gitHubPullRequestClient.fetchPullRequest(
                "https://github.com/octocat/Hello-World/pull/1347"
        );

        assertThat(summary.owner()).isEqualTo("octocat");
        assertThat(summary.repo()).isEqualTo("Hello-World");
        assertThat(summary.number()).isEqualTo(1347);
        assertThat(summary.title()).isEqualTo("Improve pull request coverage");
        assertThat(summary.author()).isEqualTo("monalisa");
        assertThat(summary.baseBranch()).isEqualTo("main");
        assertThat(summary.headBranch()).isEqualTo("feature/review-task");
        assertThat(summary.htmlUrl()).isEqualTo("https://github.com/octocat/Hello-World/pull/1347");
        assertThat(summary.changedFiles()).isEqualTo(2);
        assertThat(summary.files()).hasSize(2);
        assertThat(summary.files().get(0).filename())
                .isEqualTo("backend/src/main/java/com/example/codereview/controller/ReviewController.java");
        assertThat(summary.files().get(0).patch())
                .isEqualTo("@@ -28,6 +28,16 @@ public class ReviewController {");

        mockServer.verify();
    }

    @Test
    void shouldRejectUnsupportedPullRequestUrl() {
        assertThatThrownBy(() -> gitHubPullRequestClient.fetchPullRequest("https://gitee.com/example/repo/pull/1"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Only GitHub pull request URLs are supported");
    }

    @Test
    void shouldDistinguishUnauthorizedGitHubResponse() {
        mockServer.expect(requestTo("https://api.github.com/repos/octocat/Hello-World/pulls/1347"))
                .andRespond(withStatus(UNAUTHORIZED));

        assertThatThrownBy(() -> gitHubPullRequestClient.fetchPullRequest("https://github.com/octocat/Hello-World/pull/1347"))
                .isInstanceOf(GitHubPullRequestUnauthorizedException.class)
                .hasMessage("GitHub token is invalid or missing required access");
    }

    @Test
    void shouldDistinguishForbiddenGitHubResponse() {
        mockServer.expect(requestTo("https://api.github.com/repos/octocat/Hello-World/pulls/1347"))
                .andRespond(withStatus(FORBIDDEN));

        assertThatThrownBy(() -> gitHubPullRequestClient.fetchPullRequest("https://github.com/octocat/Hello-World/pull/1347"))
                .isInstanceOf(GitHubPullRequestForbiddenException.class)
                .hasMessage("GitHub API access was forbidden or rate limited");
    }

    @Test
    void shouldDistinguishMissingGitHubPullRequest() {
        mockServer.expect(requestTo("https://api.github.com/repos/octocat/Hello-World/pulls/1347"))
                .andRespond(withStatus(NOT_FOUND));

        assertThatThrownBy(() -> gitHubPullRequestClient.fetchPullRequest("https://github.com/octocat/Hello-World/pull/1347"))
                .isInstanceOf(GitHubPullRequestNotFoundException.class)
                .hasMessage("GitHub pull request not found");
    }

    @Test
    void shouldDistinguishNetworkFailure() {
        mockServer.expect(requestTo("https://api.github.com/repos/octocat/Hello-World/pulls/1347"))
                .andRespond(request -> {
                    throw new ResourceAccessException("Connection reset");
                });

        assertThatThrownBy(() -> gitHubPullRequestClient.fetchPullRequest("https://github.com/octocat/Hello-World/pull/1347"))
                .isInstanceOf(GitHubPullRequestNetworkException.class)
                .hasMessage("GitHub API request failed due to a network error");
    }
}
