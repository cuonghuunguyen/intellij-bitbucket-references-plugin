package com.atlassian.bitbucket.idea.pullrequest.comment.ui;

import com.atlassian.bitbucket.idea.pullrequest.User;
import com.atlassian.bitbucket.idea.pullrequest.comment.Comment;
import com.atlassian.bitbucket.idea.pullrequest.comment.model.LineCommentsBlock;

import javax.swing.*;
import java.util.Collection;

public class CommentsUIHelper {

    private CommentsUIHelper() {
    }

    public static JPanel buildCommentsBlockPanel(LineCommentsBlock lineCommentsBlock) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        for (Comment comment : lineCommentsBlock.getComments()) {
            panel.add(renderComment(comment));
        }
        return panel;
    }

    private static JComponent renderComment(Comment comment) {
        return renderComment(comment, 0);
    }

    private static JComponent renderComment(Comment comment, int depth) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(5, 5 + depth * 20, 5, 5));

        User user = comment.getCommentator();

        StringBuilder sb = new StringBuilder();
        sb.append("<html><body>");
        sb.append("<b>").append(user.getDisplayName()).append(": </b>");
        if (comment.getHtmlText() != null) {
            sb.append(comment.getHtmlText());
        } else {
            sb.append(comment.getText());
        }
        sb.append("</body></html>");
        JLabel label = new JLabel();
        label.setText(sb.toString());
        panel.add(label);
        for (Comment reply : comment.getReplyComments()) {
            panel.add(renderComment(reply, depth + 1));
        }

        return panel;
    }
}
