package com.atlassian.bitbucket.idea.pullrequest.comment;

public class DefaultCommentAnchor implements CommentAnchor {
    private final int lineNumber;
    private final FileType fileType;

    private DefaultCommentAnchor(int lineNumber, FileType fileType) {
        this.lineNumber = lineNumber;
        this.fileType = fileType;
    }

    public static DefaultCommentAnchor anchor(int lineNumber) {
        return anchor(lineNumber, FileType.TO);
    }

    public static DefaultCommentAnchor anchor(int lineNumber, FileType fileType) {
        return new DefaultCommentAnchor(lineNumber, fileType);
    }

    @Override
    public FileType getFileType() {
        return fileType;
    }

    @Override
    public int getLineNumber() {
        return lineNumber;
    }
}
