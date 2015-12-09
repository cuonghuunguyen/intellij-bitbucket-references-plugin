package com.atlassian.bitbucket.idea.pullrequest.rest;

import java.io.IOException;
import java.util.List;

public interface PullRequestRestApi {

    List<RestPullRequest> getPullRequests() throws IOException;

    RestPullRequest getPullRequest(int pullRequestId) throws IOException;

    List<RestChangedFile> getChanges(int pullRequestId) throws IOException;

    List<RestComment> getComments(int pullRequestId, String path) throws IOException;
}
