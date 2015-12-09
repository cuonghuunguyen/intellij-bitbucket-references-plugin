package com.atlassian.bitbucket.idea.pullrequest.comment;

import org.jetbrains.annotations.NotNull;

import java.util.Collection;

public interface CommentProvider {

    @NotNull
    Collection<Comment> getComments();

    @NotNull
    Collection<Comment> getComments(int lineNumber);
}
