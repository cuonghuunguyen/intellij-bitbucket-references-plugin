package com.atlassian.bitbucket.idea.comment.component;

import com.atlassian.bitbucket.idea.comment.DummyCommentProvider;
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

    private final Map<Editor, CommentEditorComponent> commentEditorComponents = new HashMap<Editor, CommentEditorComponent>();

    protected CommentComponent(Project project) {
        super(project);
    }

    @Override
    public void editorCreated(@NotNull EditorFactoryEvent editorFactoryEvent) {
        Editor editor = editorFactoryEvent.getEditor();

        CommentEditorComponent commentEditorComponent = new CommentEditorComponent(editor, new DummyCommentProvider());
        commentEditorComponents.put(editor, commentEditorComponent);
    }

    @Override
    public void editorReleased(@NotNull EditorFactoryEvent editorFactoryEvent) {
        CommentEditorComponent commentEditorComponent = commentEditorComponents.remove(editorFactoryEvent.getEditor());
        if (commentEditorComponent != null) {
            commentEditorComponent.disposeComponent();
        }
    }

    @Override
    public void initComponent() {
        EditorFactory.getInstance().addEditorFactoryListener(this, myProject);
    }

    @Override
    public void disposeComponent() {
        for (CommentEditorComponent commentEditorComponent : commentEditorComponents.values()) {
            commentEditorComponent.disposeComponent();
        }
        commentEditorComponents.clear();
    }

    @NotNull
    @Override
    public String getComponentName() {
        return "CommentComponent";
    }
}
