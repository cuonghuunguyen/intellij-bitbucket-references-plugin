package com.atlassian.bitbucket.idea.pullrequest.comment.model;

import com.atlassian.bitbucket.idea.pullrequest.comment.Comment;
import com.atlassian.bitbucket.idea.pullrequest.comment.CommentAnchor;
import com.atlassian.bitbucket.idea.pullrequest.comment.CommentProvider;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Represents comments in one file
 */
public class FileCommentsModel {

    private final CommentProvider commentProvider;
    /**
     * Path to the file with comments
     */
    private final String filePath;
    /**
     * Map of {@link LineCommentsBlock} to reuse existing objects
     */
    private final Map<Integer, LineCommentsBlock> lineCommentsBlocks;

    public FileCommentsModel(CommentProvider commentProvider, String filePath) {
        this.commentProvider = commentProvider;
        this.filePath = filePath;
        this.lineCommentsBlocks = new HashMap<Integer, LineCommentsBlock>();
    }

    public String getFilePath() {
        return filePath;
    }

    public Collection<LineCommentsBlock> getLineCommentsBlocks() {
        for (Comment comment : commentProvider.getComments()) {
            CommentAnchor anchor = comment.getAnchor();

            if (anchor != null) {
                int lineNumber = anchor.getLineNumber();
                LineCommentsBlock commentsBlock = lineCommentsBlocks.get(lineNumber);

                if (commentsBlock == null) {
                    lineCommentsBlocks.put(lineNumber, new LineCommentsBlock(lineNumber, commentProvider));
                }
            }
        }

        return Collections.unmodifiableCollection(lineCommentsBlocks.values());
    }

}