package com.atlassian.bitbucket.idea.pullrequest.comment;

public interface CommentAnchor {

    enum FileType {
        FROM, TO
    }

    FileType getFileType();

    int getLineNumber();
}
