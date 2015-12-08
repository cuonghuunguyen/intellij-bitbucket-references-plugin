package com.atlassian.bitbucket.idea.comment;

import java.util.Collection;

public interface CommentProvider {

    Collection<Comment> getComments();
}
