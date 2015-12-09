package com.atlassian.bitbucket.idea.pullrequest.change;

import com.atlassian.bitbucket.idea.pullrequest.comment.CommentsProvider;

public interface ChangedFile extends CommentsProvider {

    enum ChangeType {
        ADD,
        DELETE,
        MODIFY
    }

    int getActiveCommentsNumber();

    ChangeType getChangeType();

    String getName();

    int getOrphanedCommentsNumber();

    String getRelativePath();
}
