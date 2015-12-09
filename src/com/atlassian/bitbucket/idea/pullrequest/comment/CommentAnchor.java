package com.atlassian.bitbucket.idea.pullrequest.comment;

/**
 * Represents Comment Anchor:
 *
 * {
 *     "fromHash": "96f31e7a9061192660550dbbe982c682b52d4668",
 *     "toHash": "248e629ace89eafb17d6336ecc0e3fb32bccb820",
 *     "line": 12,
 *     "lineType": "CONTEXT",
 *     "fileType": "FROM",
 *     "path": "README.md"
 * }
 */
public interface CommentAnchor {

    enum FileType {
        FROM, TO
    }

    FileType getFileType();

    int getLineNumber();
}
