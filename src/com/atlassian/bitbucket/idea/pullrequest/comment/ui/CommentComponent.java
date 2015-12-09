package com.atlassian.bitbucket.idea.pullrequest.comment.ui;

import com.intellij.openapi.components.AbstractProjectComponent;
import com.intellij.openapi.fileEditor.FileEditorManagerListener;
import com.intellij.openapi.project.Project;

public class CommentComponent extends AbstractProjectComponent {
    private final FileEditorCommentsInjector injector;

    protected CommentComponent(Project project) {
        super(project);
        injector = new FileEditorCommentsInjector(project);
    }

    @Override
    public void initComponent() {
        myProject.getMessageBus().connect().subscribe(FileEditorManagerListener.FILE_EDITOR_MANAGER, injector);
    }
}
