package com.atlassian.bitbucket.idea.comment;

public interface CommentAnchor {

    enum FileType {
        FROM, TO
    }

    FileType getFileType();

    int getLineNumber();
}
