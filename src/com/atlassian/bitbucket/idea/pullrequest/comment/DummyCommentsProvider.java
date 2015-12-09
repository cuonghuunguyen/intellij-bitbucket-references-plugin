package com.atlassian.bitbucket.idea.pullrequest.comment;

import com.atlassian.bitbucket.idea.pullrequest.BitbucketUser;
import com.atlassian.bitbucket.idea.pullrequest.DefaultBitbucketUser;
import com.google.common.collect.ImmutableList;
import org.jetbrains.annotations.NotNull;

import java.net.URI;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;

public class DummyCommentsProvider implements CommentsProvider {

    public static final BitbucketUser COMMENTATOR = DefaultBitbucketUser.builder()
            .displayName("Daniil Penkin")
            .slug("dpenkin")
            .userUri(URI.create("https://stash.dev.internal.atlassian.com/users/dpenkin"))
            .build();

    public static final CommentAnchor ANCHOR_LINE_13 = DefaultCommentAnchor.anchor(13);

    public static final DefaultComment REPLY = DefaultComment.builder()
            .text("Hey, here I reply to myself, ~~haha~~")
            .commentator(COMMENTATOR)
            .createdDate(new Date(2015, 5, 27, 9, 27))
            .build();

    public static final DefaultComment FIRST_COMMENT = DefaultComment.builder()
            .anchor(ANCHOR_LINE_13)
            .text("This is **awesome** comment")
            .commentator(COMMENTATOR)
            .createdDate(new Date(2015, 5, 27, 8, 30))
            .replies(ImmutableList.<Comment>of(REPLY))
            .build();
    public static final DefaultComment ANOTHER_COMMENT = DefaultComment.builder()
            .anchor(ANCHOR_LINE_13)
            .text("Here's _another_ top-level comment")
            .commentator(COMMENTATOR)
            .createdDate(new Date(2015, 8, 30, 14, 22))
            .build();
    public static final DefaultComment COMMENT_ON_ANOTHER_LINE = DefaultComment.builder()
            .anchor(DefaultCommentAnchor.anchor(25))
            .text("Comment on line 25")
            .commentator(COMMENTATOR)
            .createdDate(new Date(2015, 9, 2, 22, 22))
            .build();

    @NotNull
    @Override
    public Collection<Comment> getComments() {
        return ImmutableList.<Comment>of(FIRST_COMMENT, ANOTHER_COMMENT, COMMENT_ON_ANOTHER_LINE);
    }

    @NotNull
    @Override
    public Collection<Comment> getComments(int lineNumber) {
        if (lineNumber == 13) {
            return ImmutableList.<Comment>of(FIRST_COMMENT, ANOTHER_COMMENT);
        }
        if (lineNumber == 25) {
            return ImmutableList.<Comment>of(COMMENT_ON_ANOTHER_LINE);
        }
        return Collections.emptyList();
    }
}
