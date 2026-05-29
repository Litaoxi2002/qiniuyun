package com.example.codereview.github;

public class GitHubPullRequestUnauthorizedException extends RuntimeException {

    public GitHubPullRequestUnauthorizedException(String message) {
        super(message);
    }
}
