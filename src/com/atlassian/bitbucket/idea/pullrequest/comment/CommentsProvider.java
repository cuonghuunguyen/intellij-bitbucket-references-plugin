package com.atlassian.bitbucket.idea.pullrequest.comment;

import org.jetbrains.annotations.NotNull;

import java.util.Collection;

public interface CommentsProvider {

    @NotNull
    Collection<Comment> getComments();

    @NotNull
    Collection<Comment> getComments(int lineNumber);
}
