package com.example.codereview.github;

public class GitHubPullRequestForbiddenException extends RuntimeException {

    public GitHubPullRequestForbiddenException(String message) {
        super(message);
    }
}
