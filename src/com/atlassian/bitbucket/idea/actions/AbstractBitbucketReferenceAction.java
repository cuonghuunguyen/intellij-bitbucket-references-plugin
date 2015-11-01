package com.atlassian.bitbucket.idea.actions;

import com.atlassian.bitbucket.idea.BitbucketUriBuilder;
import com.atlassian.bitbucket.idea.LinesSelection;
import com.atlassian.bitbucket.idea.components.BitbucketUriBuilderProvider;
import com.atlassian.bitbucket.idea.components.VcsContextProvider;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.actionSystem.DataContext;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.editor.SelectionModel;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.IconLoader;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.openapi.wm.WindowManager;
import com.intellij.openapi.wm.ex.StatusBarEx;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.URI;
import java.util.ArrayList;

public abstract class AbstractBitbucketReferenceAction extends AnAction {

    public AbstractBitbucketReferenceAction() {
    }

    public AbstractBitbucketReferenceAction(@Nullable String text, @Nullable String description) {
        this(text, description, "bitbucket.png");
    }

    public AbstractBitbucketReferenceAction(@Nullable String text, @Nullable String description, String iconName) {
        super(text, description, IconLoader.getIcon("/icons/" + iconName));
    }

    @Override
    public final void actionPerformed(AnActionEvent e) {
        performActionWithContext(prepareActionContext(e));
    }

    protected BitbucketReferenceActionContext prepareActionContext(AnActionEvent e) {
        Project project = e.getProject();
        if (project == null) {
            throw new IllegalStateException("No project reference on Bitbucket Reference Action call");
        }

        DataContext dataContext = e.getDataContext();
        VirtualFile file = CommonDataKeys.VIRTUAL_FILE.getData(dataContext);
        if (file == null) {
            throw new IllegalStateException("No virtual file reference on Bitbucket Reference Action call");
        }

        BitbucketUriBuilder uriBuilder = getBitbucketUriBuilder(project, file);
        if (uriBuilder == null) {
            throw new IllegalStateException("VCS is not supported on Bitbucket Reference Action call");
        }

        VcsContextProvider vcsContextProvider = project.getComponent(VcsContextProvider.class);
        if (vcsContextProvider == null) {
            throw new IllegalStateException("VCS context unavailable on Bitbucket Reference Action call");
        }

        return new BitbucketReferenceActionContext(uriBuilder, dataContext, file, project, vcsContextProvider);
    }

    private BitbucketUriBuilder getBitbucketUriBuilder(Project project, VirtualFile file) {
        BitbucketUriBuilderProvider uriBuilderProvider = project.getComponent(BitbucketUriBuilderProvider.class);
        return uriBuilderProvider.getBitbucketUriBuilder(file);
    }

    protected URI getUriToFileSourceView(BitbucketUriBuilder uriBuilder, VirtualFile file, @Nullable Editor editor, String vcsBranchName) {
        if (editor == null) {
            return uriBuilder.sourceViewOfFile(file, vcsBranchName);
        }

        SelectionModel selectionModel = editor.getSelectionModel();
        int[] starts = selectionModel.getBlockSelectionStarts();
        int[] ends = selectionModel.getBlockSelectionEnds();

        Document document = editor.getDocument();
        ArrayList<LinesSelection> linesSelections = new ArrayList<LinesSelection>(starts.length);
        for (int i = 0; i < starts.length; i++) {
            linesSelections.add(LinesSelection.of(
                    document.getLineNumber(starts[i]) + 1,
                    document.getLineNumber(ends[i]) + 1
            ));
        }
        return uriBuilder.sourceViewOfFileWithSelectedLines(file, linesSelections, vcsBranchName);
    }

    protected abstract void performActionWithContext(BitbucketReferenceActionContext context);

    protected void setStatusBarText(@NotNull Project project, String message) {
        StatusBarEx statusBar = (StatusBarEx) WindowManager.getInstance().getStatusBar(project);
        if (statusBar != null) {
            statusBar.setInfo(message);
        }
    }

    protected boolean shouldBeEnabled(@NotNull Project project, @NotNull VirtualFile file, @NotNull AnActionEvent e) {
        return true;
    }

    @Override
    public final void update(AnActionEvent e) {
        Project project = e.getProject();
        VirtualFile file = CommonDataKeys.VIRTUAL_FILE.getData(e.getDataContext());
        e.getPresentation().setEnabledAndVisible(project != null && file != null &&
                getBitbucketUriBuilder(project, file) != null && shouldBeEnabled(project, file, e));
    }

    protected static class BitbucketReferenceActionContext {
        private final BitbucketUriBuilder bitbucketUriBuilder;
        private final DataContext dataContext;
        private final VirtualFile file;
        private final Project project;
        private final VcsContextProvider vcsContextProvider;

        private BitbucketReferenceActionContext(
                BitbucketUriBuilder bitbucketUriBuilder,
                DataContext dataContext,
                VirtualFile file,
                Project project,
                VcsContextProvider vcsContextProvider) {
            this.bitbucketUriBuilder = bitbucketUriBuilder;
            this.dataContext = dataContext;
            this.file = file;
            this.project = project;
            this.vcsContextProvider = vcsContextProvider;
        }

        public BitbucketUriBuilder getUriBuilder() {
            return bitbucketUriBuilder;
        }

        public DataContext getDataContext() {
            return dataContext;
        }

        public VirtualFile getFile() {
            return file;
        }

        public Project getProject() {
            return project;
        }

        public VcsContextProvider getVcsContextProvider() {
            return vcsContextProvider;
        }
    }
}
