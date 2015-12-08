package com.atlassian.bitbucket.idea.comment.component;

import com.atlassian.bitbucket.idea.comment.Comment;
import com.atlassian.bitbucket.idea.comment.CommentAnchor;
import com.atlassian.bitbucket.idea.comment.CommentProvider;
import com.intellij.openapi.components.BaseComponent;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.editor.markup.HighlighterLayer;
import com.intellij.openapi.editor.markup.MarkupModel;
import com.intellij.openapi.editor.markup.RangeHighlighter;
import com.intellij.openapi.editor.markup.TextAttributes;
import com.intellij.ui.JBColor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

public class CommentEditorComponent implements BaseComponent {
    private static final JBColor HIGHLIGHT_COLOR = JBColor.ORANGE;
    private static final int HIGHLIGHT_LEVEL = HighlighterLayer.CARET_ROW + 1;

    private final Editor editor;
    private final CommentProvider commentProvider;
    private final Map<Integer, RangeHighlighter> highlighters;

    public CommentEditorComponent(Editor editor, CommentProvider commentProvider) {
        this.editor = editor;
        this.commentProvider = commentProvider;
        this.highlighters = new HashMap<Integer, RangeHighlighter>();
        // TODO execute in thread
        highlightLinesWithComments();
    }

    @Override
    public void initComponent() {
    }

    @Override
    public void disposeComponent() {
        MarkupModel markupModel = editor.getMarkupModel();
        for (RangeHighlighter highlighter : highlighters.values()) {
            markupModel.removeHighlighter(highlighter);
        }
        highlighters.clear();
    }

    @NotNull
    @Override
    public String getComponentName() {
        return "CommentEditorComponent";
    }

    private void highlightLinesWithComments() {
        Collection<Comment> comments = commentProvider.getComments();

        Map<Integer, Integer> lineCommentCounters = countCommentsOnLines(comments);

        for (Map.Entry<Integer, Integer> entry : lineCommentCounters.entrySet()) {
            highlightLine(entry.getKey(), String.format("Comments: %d", (int) entry.getValue()));
        }
    }

    /**
     * @return map from line number to count of comments for line with that number
     */
    private Map<Integer, Integer> countCommentsOnLines(Collection<Comment> comments) {
        Map<Integer, Integer> counts = new HashMap<Integer, Integer>();

        for (Comment comment : comments) {
            // only top-level comments have anchors
            CommentAnchor anchor = comment.getAnchor();
            if (anchor != null) {
                int lineNumber = anchor.getLineNumber();

                Integer currentValue = counts.get(lineNumber);
                if (currentValue == null) {
                    currentValue = 0;
                }

                // updating current value with itself and number of comments underneath
                counts.put(lineNumber, currentValue + countCommentsUnder(comment) + 1);
            }
        }

        return counts;
    }

    /**
     * @param comment comment to analyse
     * @return number of comments under given comment, i.e. integer in range [0; INFINITY)
     */
    private int countCommentsUnder(Comment comment) {
        int count = 0;
        for (Comment reply : comment.getReplyComments()) {
            count += countCommentsUnder(reply) + 1; // reply itself and its children
        }
        return count;
    }


    private void highlightLine(int lineNumber, @Nullable String stripeMarkTooltip) {
        TextAttributes retVal = new TextAttributes();
        retVal.setBackgroundColor(HIGHLIGHT_COLOR);
        RangeHighlighter lineHighlighter = editor.getMarkupModel()
                .addLineHighlighter(lineNumber, HIGHLIGHT_LEVEL, retVal);

        lineHighlighter.setErrorStripeMarkColor(JBColor.RED);
        if (stripeMarkTooltip != null) {
            lineHighlighter.setErrorStripeTooltip(stripeMarkTooltip);
        }

        highlighters.put(lineNumber, lineHighlighter);
    }
}
