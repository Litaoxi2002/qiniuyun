package com.example.codereview.github;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class GitHubPullRequestClient {

    private static final Pattern PULL_REQUEST_URL_PATTERN = Pattern.compile(
            "^https://github\\.com/([^/]+)/([^/]+)/pull/(\\d+)(?:[/?#].*)?$"
    );

    private final RestClient restClient;
    private final String token;

    public GitHubPullRequestClient(
            RestClient.Builder restClientBuilder,
            @Value("${github.api-base-url:https://api.github.com}") String apiBaseUrl,
            @Value("${github.token:}") String token
    ) {
        this.restClient = restClientBuilder
                .baseUrl(apiBaseUrl)
                .defaultHeader(HttpHeaders.ACCEPT, "application/vnd.github+json")
                .build();
        this.token = token;
    }

    public GitHubPullRequestSummary fetchPullRequest(String prUrl) {
        GitHubPullRequestReference reference = parsePullRequestUrl(prUrl);

        try {
            GitHubPullRequestResponse response = restClient.get()
                    .uri("/repos/{owner}/{repo}/pulls/{number}",
                            reference.owner(),
                            reference.repo(),
                            reference.number())
                    .headers(headers -> {
                        if (!token.isBlank()) {
                            headers.setBearerAuth(token);
                        }
                    })
                    .retrieve()
                    .body(GitHubPullRequestResponse.class);

            if (response == null
                    || response.user() == null
                    || response.base() == null
                    || response.head() == null) {
                throw new GitHubPullRequestApiException("GitHub API returned an incomplete pull request response");
            }

            return new GitHubPullRequestSummary(
                    reference.owner(),
                    reference.repo(),
                    response.number(),
                    response.title(),
                    response.user().login(),
                    response.state(),
                    response.base().ref(),
                    response.head().ref(),
                    response.htmlUrl()
            );
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == 404) {
                throw new GitHubPullRequestNotFoundException("GitHub pull request not found");
            }

            throw new GitHubPullRequestApiException(
                    "GitHub API request failed with status " + exception.getStatusCode().value()
            );
        } catch (RestClientException exception) {
            throw new GitHubPullRequestApiException("GitHub API request failed");
        }
    }

    private GitHubPullRequestReference parsePullRequestUrl(String prUrl) {
        Matcher matcher = PULL_REQUEST_URL_PATTERN.matcher(prUrl);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Only GitHub pull request URLs are supported");
        }

        return new GitHubPullRequestReference(
                matcher.group(1),
                matcher.group(2),
                Integer.parseInt(matcher.group(3))
        );
    }

    private record GitHubPullRequestReference(String owner, String repo, int number) {
    }

    private record GitHubPullRequestResponse(
            int number,
            String title,
            String state,
            @JsonProperty("html_url")
            String htmlUrl,
            GitHubUserResponse user,
            GitHubBranchResponse base,
            GitHubBranchResponse head
    ) {
    }

    private record GitHubUserResponse(String login) {
    }

    private record GitHubBranchResponse(String ref) {
    }
}
