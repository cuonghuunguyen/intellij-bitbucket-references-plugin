package com.atlassian.bitbucket.idea.pullrequest.comment;

import com.atlassian.bitbucket.idea.pullrequest.BitbucketUser;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Date;
import java.util.List;

/**
 * Represents a comment:
 *
 * {
 *     "properties": {
 *         "repositoryId": 8456
 *     },
 *     "id": 131703,
 *     "version": 0,
 *     "text": "Hey guys, I want to comment here too.",
 *     "author": {
 *         ...
 *     },
 *     "createdDate": 1449532120000,
 *     "updatedDate": 1449532120000,
 *     "comments": [],
 *     "anchor": {
 *         "fromHash": "96f31e7a9061192660550dbbe982c682b52d4668",
 *         "toHash": "248e629ace89eafb17d6336ecc0e3fb32bccb820",
 *         "line": 12,
 *         "lineType": "CONTEXT",
 *         "fileType": "FROM",
 *         "path": "README.md"
 *     },
 *     "tasks": [],
 *     "permittedOperations": {
 *         "editable": true,
 *         "deletable": true
 *     }
 * },
 */
public interface Comment {

    @Nullable
    CommentAnchor getAnchor();
    /**
     * Raw markdown text of commit
     */
    @NotNull
    String getText();

    @NotNull
    BitbucketUser getCommentator();

    @NotNull
    Date getCreatedDate();

    @NotNull
    Date getUpdatedDate();

    @NotNull
    List<Comment> getReplyComments();

    boolean isEditable();

    boolean isDeletable();

    int getVersion();
}
