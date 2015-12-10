package com.atlassian.bitbucket.idea.pullrequest.rest;

import com.atlassian.bitbucket.idea.rest.RestClient;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.util.List;

public class DefaultPullRequestRestApi implements PullRequestRestApi {
    private static final String PULL_REQUESTS_PATH = "pull-requests";
    private static final String PULL_REQUEST_PATH_PATTERN = "pull-requests/%d";
    private static final String PULL_REQUEST_CHANGES_PATH_PATTERN = "pull-requests/%d/changes";
    private static final String PULL_REQUEST_DIFF_PATH_PATTERN = "pull-requests/%d/diff/%s?markup=true";

    private final RestClient restClient;

    public DefaultPullRequestRestApi(RestClient restClient) {
        this.restClient = restClient;
    }

    @Override
    public List<RestPullRequest> getPullRequests() throws IOException {
        JsonObject response = restClient.get(PULL_REQUESTS_PATH);
        return RestParser.parsePullRequests(response);
    }

    @Override
    public RestPullRequest getPullRequest(long pullRequestId) throws IOException {
        JsonObject response = restClient.get(String.format(PULL_REQUEST_PATH_PATTERN, pullRequestId));
        return RestParser.parsePullRequest(response);
    }

    @Override
    public List<RestChangedFile> getChanges(long pullRequestId) throws IOException {
        JsonObject response = restClient.get(String.format(PULL_REQUEST_CHANGES_PATH_PATTERN, pullRequestId));
        return RestParser.parseChangedFiles(response);
    }

    @Override
    public List<RestComment> getComments(long pullRequestId, String path) throws IOException {
        JsonObject response = restClient.get(String.format(PULL_REQUEST_DIFF_PATH_PATTERN, pullRequestId, path));
        return RestParser.parseCommentsFromDiff(response);
    }
}
