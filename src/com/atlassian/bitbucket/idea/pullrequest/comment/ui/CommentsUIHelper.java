package com.atlassian.bitbucket.idea.pullrequest.comment.ui;

import com.atlassian.bitbucket.idea.pullrequest.comment.Comment;
import com.atlassian.bitbucket.idea.pullrequest.comment.model.LineCommentsBlock;

import javax.swing.*;
import java.util.Collection;

public class CommentsUIHelper {

    private CommentsUIHelper() {
    }

    public static JPanel buildCommentsBlockPanel(LineCommentsBlock lineCommentsBlock) {
        JPanel panel = new JPanel();
        JLabel label = new JLabel(collectComments(lineCommentsBlock.getComments()));
        panel.add(label);
        return panel;
    }

    private static String collectComments(Collection<Comment> comments) {
        StringBuilder sb = new StringBuilder();
        for (Comment comment : comments) {
            sb = collectComments(sb, comment, 0);
        }
        return sb.toString();
    }

    private static StringBuilder collectComments(StringBuilder sb, Comment comment, int level) {
        for (int i = 0; i < level * 4; i++) {
            sb.append(' ');
        }
        sb.append(comment.getText()).append('\n');
        for (Comment reply : comment.getReplyComments()) {
            collectComments(sb, reply, level + 1);
        }
        return sb;
    }

}
