package com.atlassian.bitbucket.idea.pullrequest.comment.ui;

import com.atlassian.bitbucket.idea.pullrequest.comment.model.FileCommentsModel;
import com.atlassian.bitbucket.idea.pullrequest.comment.model.LineCommentsBlock;
import com.intellij.openapi.Disposable;
import com.intellij.openapi.editor.Editor;

import java.util.ArrayList;
import java.util.Collection;

public class FileCommentsRenderer implements Disposable {

    private final Editor editor;
    private final FileCommentsModel fileCommentsModel;

    private final Collection<LineCommentsBlockRenderer> commentsBlockRenderers;

    public FileCommentsRenderer(Editor editor, FileCommentsModel fileCommentsModel) {
        this.editor = editor;
        this.fileCommentsModel = fileCommentsModel;
        this.commentsBlockRenderers = new ArrayList<LineCommentsBlockRenderer>();

        createCommentsBlocksRenderers();
    }

    public void hidePopups() {
        for (LineCommentsBlockRenderer commentsBlockRenderer : commentsBlockRenderers) {
            commentsBlockRenderer.hideBalloon();
        }
    }

    @Override
    public void dispose() {
        for (LineCommentsBlockRenderer commentsBlockRenderer : commentsBlockRenderers) {
            commentsBlockRenderer.dispose();
        }
        commentsBlockRenderers.clear();
    }

    private void createCommentsBlocksRenderers() {
        for (LineCommentsBlock lineCommentsBlock : fileCommentsModel.getLineCommentsBlocks()) {
            commentsBlockRenderers.add(new LineCommentsBlockRenderer(editor, lineCommentsBlock));
        }
    }
}
