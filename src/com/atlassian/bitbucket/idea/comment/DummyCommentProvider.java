package com.atlassian.bitbucket.idea.comment;

import com.google.common.collect.ImmutableList;

import java.net.URI;
import java.util.Collection;
import java.util.Date;

public class DummyCommentProvider implements CommentProvider {
    @Override
    public Collection<Comment> getCommentsForFile(String filePath) {
        BitbucketUser commentator = DefaultBitbucketUser.builder()
                .displayName("Daniil Penkin")
                .slug("dpenkin")
                .userUri(URI.create("https://stash.dev.internal.atlassian.com/users/dpenkin"))
                .build();

        CommentAnchor anchorLine3 = DefaultCommentAnchor.anchor(3);


        DefaultComment reply = DefaultComment.builder()
                .text("Hey, here I reply to myself, ~~haha~~")
                .commentator(commentator)
                .createdDate(new Date(2015, 5, 27, 9, 27))
                .build();

        DefaultComment firstComment = DefaultComment.builder()
                .anchor(anchorLine3)
                .text("This is **awesome** comment")
                .commentator(commentator)
                .createdDate(new Date(2015, 5, 27, 8, 30))
                .replies(ImmutableList.<Comment>of(reply))
                .build();

        DefaultComment anotherComment = DefaultComment.builder()
                .anchor(anchorLine3)
                .text("Here's _another_ top-level comment")
                .commentator(commentator)
                .createdDate(new Date(2015, 8, 30, 14, 22))
                .build();

        DefaultComment commentOnAnotherLine = DefaultComment.builder()
                .anchor(DefaultCommentAnchor.anchor(5))
                .text("Comment on line 5")
                .commentator(commentator)
                .createdDate(new Date(2015, 9, 2, 22, 22))
                .build();

        return ImmutableList.<Comment>of(firstComment, anotherComment, commentOnAnotherLine);
    }
}
