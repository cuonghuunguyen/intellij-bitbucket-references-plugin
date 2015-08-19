package com.atlassian.bitbucket.idea.actions;

import com.atlassian.bitbucket.idea.vcs.VcsInfo;
import com.atlassian.bitbucket.idea.vcs.VcsInformationProvider;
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

        VcsInfo vcsInfo = getVcsInformationFor(project, file);
        if (!vcsInfo.isSupported()) {
            throw new IllegalStateException("VCS is not supported on Bitbucket Reference Action call");
        }

        Editor editor = CommonDataKeys.EDITOR.getData(dataContext);
        if (editor != null) {
            generateLinkForEditedFile(project, vcsInfo, file, editor);
        } else {
            generateLinkForNonEditedFile(project, vcsInfo, file);
        }
    }

    private void generateLinkForEditedFile(Project project, VcsInfo vcsInfo, VirtualFile file, Editor editor) {
        Document document = editor.getDocument();

        SelectionModel selectionModel = editor.getSelectionModel();
        int[] starts = selectionModel.getBlockSelectionStarts();
        int[] ends = selectionModel.getBlockSelectionEnds();

        StringBuilder sb = new StringBuilder();
        String prefix = "";
        for (int i = 0; i < starts.length; i++) { // TODO fix excessive line number mentions e.g. 1,2,2,2-4
            sb.append(prefix);
            prefix = ",";
            int startLine = document.getLineNumber(starts[i]);
            int endLine = document.getLineNumber(ends[i]);
            sb.append(startLine);
            if (endLine > startLine) {
                sb.append('-').append(endLine);
            }
        }

        String linesReference = sb.toString();
        generateLinkFor(project, vcsInfo, file, linesReference);
    }

    private void generateLinkForNonEditedFile(Project project, VcsInfo vcsInfo, VirtualFile file) {
        generateLinkFor(project, vcsInfo, file, null);
    }

    private void generateLinkFor(Project project, VcsInfo vcsInfo, VirtualFile file, @Nullable String lineReference) {
        String fileUrl = file.getPresentableUrl();
        String basePath = project.getBasePath(); // TODO check in update() for nullness
        String relativeUrl = fileUrl.substring(basePath.length());

        String toCopy = vcsInfo.getRepositoryUrl() + relativeUrl;
        if (lineReference != null) {
            toCopy += "#" + lineReference;
        }
        CopyPasteManager.getInstance().setContents(new StringSelection(toCopy));
        setStatusBarText(project, toCopy + " has been copied");
    }

    @Override
    public void update(AnActionEvent e) {
        Project project = e.getProject();
        VirtualFile virtualFile = CommonDataKeys.VIRTUAL_FILE.getData(e.getDataContext());
        if (project != null && virtualFile != null) {
            VcsInfo vcsInfo = getVcsInformationFor(project, virtualFile);
            e.getPresentation().setEnabledAndVisible(vcsInfo.isSupported());
        } else {
            e.getPresentation().setEnabledAndVisible(false);
        }
    }

    private VcsInfo getVcsInformationFor(Project project, VirtualFile file) {
        VcsInformationProvider vcsInformationProvider = project.getComponent(VcsInformationProvider.class);
        return vcsInformationProvider.getVcsInformationForFile(file);
    }


}
