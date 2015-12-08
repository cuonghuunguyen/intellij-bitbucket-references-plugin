package com.atlassian.bitbucket.idea.comment.component;

import com.atlassian.bitbucket.idea.comment.DummyCommentProvider;
import com.atlassian.bitbucket.idea.comment.model.FileCommentsModel;
import com.atlassian.bitbucket.idea.comment.ui.FileCommentsRenderer;
import com.intellij.openapi.components.AbstractProjectComponent;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.editor.EditorFactory;
import com.intellij.openapi.editor.event.EditorFactoryEvent;
import com.intellij.openapi.editor.event.EditorFactoryListener;
import com.intellij.openapi.project.Project;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

public class CommentComponent extends AbstractProjectComponent implements EditorFactoryListener {

    private final Map<Editor, FileCommentsRenderer> renderers = new HashMap<Editor, FileCommentsRenderer>();

    protected CommentComponent(Project project) {
        super(project);
    }

    @Override
    public void editorCreated(@NotNull EditorFactoryEvent editorFactoryEvent) {
        Editor editor = editorFactoryEvent.getEditor();
        // TODO replace with real
        DummyCommentProvider commentProvider = new DummyCommentProvider();
        String path = "/path/to/the/file";

        // TODO find file for editor created
        FileCommentsRenderer commentsRenderer = new FileCommentsRenderer(editor, new FileCommentsModel(commentProvider, path));

        renderers.put(editor, commentsRenderer);
    }

    @Override
    public void editorReleased(@NotNull EditorFactoryEvent editorFactoryEvent) {
        FileCommentsRenderer renderer = renderers.remove(editorFactoryEvent.getEditor());
        if (renderer != null) {
            renderer.dispose();
        }
    }

    @Override
    public void initComponent() {
        EditorFactory.getInstance().addEditorFactoryListener(this, myProject);
    }

    @Override
    public void disposeComponent() {
        for (FileCommentsRenderer renderer : renderers.values()) {
            renderer.dispose();
        }
        renderers.clear();
    }

    @NotNull
    @Override
    public String getComponentName() {
        return "CommentComponent";
    }
}
