package com.example.codereview.github;

public class GitHubPullRequestNotFoundException extends RuntimeException {

    public GitHubPullRequestNotFoundException(String message) {
        super(message);
    }
}
