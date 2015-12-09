package com.atlassian.bitbucket.idea.pullrequest.comment.ui;

import com.atlassian.bitbucket.idea.Constants;
import com.atlassian.bitbucket.idea.pullrequest.comment.DummyCommentProvider;
import com.atlassian.bitbucket.idea.pullrequest.comment.model.FileCommentsModel;
import com.atlassian.bitbucket.idea.pullrequest.comment.ui.FileCommentsRenderer;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.fileEditor.*;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

public class FileEditorCommentsInjector implements FileEditorManagerListener {
    private static final Logger log = Logger.getInstance(Constants.LOGGER_NAME);

    private final Project project;
    private final Map<VirtualFile, FileCommentsRenderer> renderers;

    public FileEditorCommentsInjector(Project project) {
        this.project = project;
        this.renderers = new HashMap<VirtualFile, FileCommentsRenderer>();
    }

    @Override
    public void fileOpened(@NotNull FileEditorManager fileEditorManager, @NotNull VirtualFile virtualFile) {
        FileEditor[] allEditors = fileEditorManager.getAllEditors();
        for (FileEditor editor : allEditors) {
            inject(editor, virtualFile);
        }
    }

    @Override
    public void fileClosed(@NotNull FileEditorManager fileEditorManager, @NotNull VirtualFile virtualFile) {
        FileCommentsRenderer renderer = renderers.remove(virtualFile);
        if (renderer != null) {
            renderer.dispose();
        }
    }

    @Override
    public void selectionChanged(@NotNull FileEditorManagerEvent fileEditorManagerEvent) {
    }

    private void inject(FileEditor fileEditor, VirtualFile file) {
        if (!(fileEditor instanceof TextEditor)) {
            log.debug("Injection failed, only text editors are supported currently.");
            return;
        }

        // TODO replace with real
        String path = "/path/to/the/file";
        DummyCommentProvider commentProvider = new DummyCommentProvider();

        // TODO find file for editor created
        TextEditor textEditor = (TextEditor) fileEditor;
        FileCommentsRenderer commentsRenderer =
                new FileCommentsRenderer(textEditor.getEditor(), new FileCommentsModel(commentProvider, path));
        renderers.put(file, commentsRenderer);
    }
}
