package com.atlassian.bitbucket.idea.actions;

import com.atlassian.bitbucket.idea.BitbucketActionContext;
import com.atlassian.bitbucket.idea.BitbucketUriBuilder;
import com.atlassian.bitbucket.idea.Constants;
import com.atlassian.bitbucket.idea.LinesSelection;
import com.atlassian.bitbucket.idea.components.BitbucketUriBuilderProvider;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.editor.SelectionModel;
import com.intellij.openapi.project.DumbAwareAction;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.IconLoader;
import com.intellij.openapi.vcs.FileStatus;
import com.intellij.openapi.vcs.FileStatusManager;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.openapi.wm.WindowManager;
import com.intellij.openapi.wm.ex.StatusBarEx;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.URI;
import java.util.ArrayList;

public abstract class AbstractBitbucketReferenceAction extends DumbAwareAction {
    private static final String DEFAULT_ICON = "bitbucket.png";

    private static final Logger log = Logger.getInstance(Constants.LOGGER_NAME);

    public AbstractBitbucketReferenceAction() {
        this(null, null);
    }

    public AbstractBitbucketReferenceAction(String iconName) {
        this(null, null, iconName);
    }

    public AbstractBitbucketReferenceAction(@Nullable String text, @Nullable String description) {
        this(text, description, DEFAULT_ICON);
    }

    public AbstractBitbucketReferenceAction(@Nullable String text, @Nullable String description, @NotNull String icon) {
        super(text, description, IconLoader.getIcon("/icons/" + icon));
    }

    @Override
    public final void actionPerformed(AnActionEvent e) {
        performActionWithContext(BitbucketActionContext.create(e));
    }

    // TODO copy-pasted to BitbucketActionContext
    private BitbucketUriBuilder getBitbucketUriBuilder(Project project, VirtualFile file) {
        BitbucketUriBuilderProvider uriBuilderProvider = project.getComponent(BitbucketUriBuilderProvider.class);
        return uriBuilderProvider.getBitbucketUriBuilder(file);
    }

    protected URI getUriToFileSourceView(BitbucketUriBuilder uriBuilder, VirtualFile file, @Nullable Editor editor, String vcsRef) {
        if (editor == null) {
            return uriBuilder.sourceViewOfFile(file, vcsRef);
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
        return uriBuilder.sourceViewOfFileWithSelectedLines(file, linesSelections, vcsRef);
    }

    protected abstract void performActionWithContext(BitbucketActionContext context);

    protected void setStatusBarText(@NotNull Project project, String message) {
        StatusBarEx statusBar = (StatusBarEx) WindowManager.getInstance().getStatusBar(project);
        if (statusBar != null) {
            statusBar.setInfo(message);
            log.debug(String.format("Updated status bar with message '%s'", message));
        }
    }

    protected boolean shouldBeEnabled(@NotNull Project project, @NotNull VirtualFile file, @NotNull AnActionEvent e) {
        FileStatusManager fileStatusManager = FileStatusManager.getInstance(project);
        FileStatus status = fileStatusManager.getStatus(file);
        return  status != FileStatus.UNKNOWN && status != FileStatus.IGNORED;
    }

    @Override
    public final void update(AnActionEvent event) {
        Project project = event.getProject();
        VirtualFile file = CommonDataKeys.VIRTUAL_FILE.getData(event.getDataContext());

        if (project != null && file != null && shouldBeEnabled(project, file, event)) {
            BitbucketUriBuilder bitbucketUriBuilder = getBitbucketUriBuilder(project, file);
            boolean enabled = bitbucketUriBuilder != null;
            log.debug(String.format("%s %s action for file '%s'", enabled ? "Enabled" : "Disabled", getClass().getSimpleName(), file));
            event.getPresentation().setEnabledAndVisible(enabled);
        } else {
            event.getPresentation().setEnabledAndVisible(false);
        }
    }
}
