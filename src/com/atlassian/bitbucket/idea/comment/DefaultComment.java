package com.atlassian.bitbucket.idea.comment;

import java.util.Collections;
import java.util.Date;
import java.util.List;

public class DefaultComment implements Comment {
    private CommentAnchor anchor;
    private final String text;
    private final BitbucketUser commentator;
    private final Date createdDate;
    private final Date updatedDate;
    private final List<Comment> replies;
    private final boolean isEditable;
    private final boolean isDeletable;
    private final int version;

    private DefaultComment(Builder builder) {
        anchor = builder.anchor;
        text = builder.text;
        commentator = builder.commentator;
        createdDate = builder.createdDate;
        updatedDate = builder.updatedDate;
        replies = builder.replies;
        isEditable = builder.isEditable;
        isDeletable = builder.isDeletable;
        version = builder.version;
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public CommentAnchor getAnchor() {
        return anchor;
    }

    @Override
    public String getText() {
        return text;
    }

    @Override
    public BitbucketUser getCommentator() {
        return commentator;
    }

    @Override
    public Date getCreatedDate() {
        return createdDate;
    }

    @Override
    public Date getUpdatedDate() {
        return updatedDate;
    }

    @Override
    public List<Comment> getReplyComments() {
        return replies;
    }

    @Override
    public boolean isEditable() {
        return isEditable;
    }

    @Override
    public boolean isDeletable() {
        return isDeletable;
    }

    @Override
    public int getVersion() {
        return version;
    }

    public static final class Builder {
        private CommentAnchor anchor;
        private String text;
        private BitbucketUser commentator;
        private Date createdDate;
        private Date updatedDate;
        private List<Comment> replies;
        private boolean isEditable;
        private boolean isDeletable;
        private int version;

        private Builder() {
            replies = Collections.emptyList();
        }

        public Builder anchor(CommentAnchor anchor) {
            this.anchor = anchor;
            return this;
        }

        public Builder text(String text) {
            this.text = text;
            return this;
        }

        public Builder commentator(BitbucketUser commentator) {
            this.commentator = commentator;
            return this;
        }

        public Builder createdDate(Date createdDate) {
            this.createdDate = createdDate;
            return this;
        }

        public Builder updatedDate(Date updatedDate) {
            this.updatedDate = updatedDate;
            return this;
        }

        public Builder replies(List<Comment> replies) {
            this.replies = replies;
            return this;
        }

        public Builder isEditable(boolean isEditable) {
            this.isEditable = isEditable;
            return this;
        }

        public Builder isDeletable(boolean isDeletable) {
            this.isDeletable = isDeletable;
            return this;
        }

        public Builder version(int version) {
            this.version = version;
            return this;
        }

        public DefaultComment build() {
            return new DefaultComment(this);
        }
    }
}
