package com.atlassian.bitbucket.idea.pullrequest.rest;

import com.atlassian.bitbucket.idea.pullrequest.PullRequest;
import com.atlassian.bitbucket.idea.pullrequest.change.ChangedFile;
import com.atlassian.bitbucket.idea.pullrequest.comment.Comment;

import java.io.IOException;
import java.util.Collection;

public interface PullRequestRestApi {

    Collection<RestPullRequest> getPullRequests() throws IOException;

    RestPullRequest getPullRequest(int pullRequestId) throws IOException;

    Collection<RestChangedFile> getChanges(int pullRequestId) throws IOException;

    Collection<RestComment> getComments(int pullRequestId, String path) throws IOException;
}
