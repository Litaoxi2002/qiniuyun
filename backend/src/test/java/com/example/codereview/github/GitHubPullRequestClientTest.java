package com.example.codereview.github;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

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

        mockServer.verify();
    }

    @Test
    void shouldRejectUnsupportedPullRequestUrl() {
        assertThatThrownBy(() -> gitHubPullRequestClient.fetchPullRequest("https://gitee.com/example/repo/pull/1"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Only GitHub pull request URLs are supported");
    }
}
