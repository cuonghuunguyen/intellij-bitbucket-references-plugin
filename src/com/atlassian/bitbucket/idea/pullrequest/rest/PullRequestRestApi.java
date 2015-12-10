package com.atlassian.bitbucket.idea.pullrequest.rest;

import com.atlassian.bitbucket.idea.pullrequest.comment.Comment;

import java.io.IOException;
import java.util.List;

public interface PullRequestRestApi {

    List<RestPullRequest> getPullRequests() throws IOException;

    RestPullRequest getPullRequest(long pullRequestId) throws IOException;

    List<RestChangedFile> getChanges(long pullRequestId) throws IOException;

    List<RestComment> getComments(long pullRequestId, String path) throws IOException;

    void replyToComment(long pullRequestId, Comment comment, String text) throws IOException;
}
