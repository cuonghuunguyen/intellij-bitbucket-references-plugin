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
import com.intellij.openapi.ide.CopyPasteManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.openapi.wm.WindowManager;
import com.intellij.openapi.wm.ex.StatusBarEx;
import org.jetbrains.annotations.Nullable;

import java.awt.datatransfer.StringSelection;
import java.net.URI;
import java.util.ArrayList;

public class CopyBitbucketFileReferenceAction extends AnAction {

    private static void setStatusBarText(Project project, String message) {
        if (project != null) {
            final StatusBarEx statusBar = (StatusBarEx) WindowManager.getInstance().getStatusBar(project);
            if (statusBar != null) {
                statusBar.setInfo(message);
            }
        }
    }

    @Override
    public void actionPerformed(AnActionEvent e) {
        Project project = e.getProject();
        if (project == null) {
            throw new IllegalStateException("No project reference on Bitbucket Reference Action call");
        }

        DataContext dataContext = e.getDataContext();
        VirtualFile file = CommonDataKeys.VIRTUAL_FILE.getData(e.getDataContext());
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

        String vcsBranchName = vcsContextProvider.getCurrentVcsBranchName(file);
        URI linkUri = getUriToFileSourceView(uriBuilder, file, CommonDataKeys.EDITOR.getData(dataContext), vcsBranchName);

        String toCopy = linkUri.toString();
        CopyPasteManager.getInstance().setContents(new StringSelection(toCopy));
        setStatusBarText(project, toCopy + " has been copied");
    }

    private URI getUriToFileSourceView(BitbucketUriBuilder uriBuilder, VirtualFile file, @Nullable Editor editor, String vcsBranchName) {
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
                            document.getLineNumber(starts[i]),
                            document.getLineNumber(ends[i]))
            );
        }
        return uriBuilder.sourceViewOfFileWithSelectedLines(file, linesSelections, vcsBranchName);
    }

    @Override
    public void update(AnActionEvent e) {
        Project project = e.getProject();
        VirtualFile virtualFile = CommonDataKeys.VIRTUAL_FILE.getData(e.getDataContext());

        e.getPresentation().setEnabledAndVisible(
                project != null && virtualFile != null && getBitbucketUriBuilder(project, virtualFile) != null
        );
    }

    private BitbucketUriBuilder getBitbucketUriBuilder(Project project, VirtualFile file) {
        BitbucketUriBuilderProvider uriBuilderProvider = project.getComponent(BitbucketUriBuilderProvider.class);
        return uriBuilderProvider.getBitbucketUriBuilder(file);
    }
}
