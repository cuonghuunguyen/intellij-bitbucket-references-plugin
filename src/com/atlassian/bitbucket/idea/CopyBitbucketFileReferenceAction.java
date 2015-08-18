package com.atlassian.bitbucket.idea;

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

    @Override
    public void actionPerformed(AnActionEvent e) {
        DataContext dataContext = e.getDataContext();

        VirtualFile virtualFile = CommonDataKeys.VIRTUAL_FILE.getData(e.getDataContext());
        if (virtualFile == null) {
            throw new IllegalStateException("No Bitbucket reference if no virtual file selected");
        }

        Project project = CommonDataKeys.PROJECT.getData(dataContext);
        Editor editor = CommonDataKeys.EDITOR.getData(dataContext);

        if (project != null && editor != null) {
            generateLinkForEditedFile(project, virtualFile, editor);
        } else {
            generateLinkForNonEditedFile(project, virtualFile);
        }
    }

    private void generateLinkForEditedFile(Project project, VirtualFile file, Editor editor) {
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
        generateLinkFor(project, file, linesReference);
    }

    private void generateLinkForNonEditedFile(Project project, VirtualFile file) {
        generateLinkFor(project, file, null);
    }

    private void generateLinkFor(Project project, VirtualFile file, @Nullable String lineReference) {
        String fileUrl = file.getPresentableUrl();
        String basePath = project.getBasePath(); // TODO check in update() for nullness
        String relativeUrl = fileUrl.substring(basePath.length());

        String baseBitbucketUrl = PropertiesProviderAccess.getInstance().getBitbucketRepositoryBaseURL();

        String toCopy = baseBitbucketUrl + relativeUrl;
        if (lineReference != null) {
            toCopy += "#" + lineReference;
        }
        CopyPasteManager.getInstance().setContents(new StringSelection(toCopy));
        setStatusBarText(project, toCopy + " has been copied");
    }

    private static void setStatusBarText(Project project, String message) {
        if (project != null) {
            final StatusBarEx statusBar = (StatusBarEx) WindowManager.getInstance().getStatusBar(project);
            if (statusBar != null) {
                statusBar.setInfo(message);
            }
        }
    }

    @Override
    public void update(AnActionEvent e) {
        VirtualFile virtualFile = CommonDataKeys.VIRTUAL_FILE.getData(e.getDataContext());
        if (virtualFile == null) {
            e.getPresentation().setEnabledAndVisible(false);
            return;
        }

        PropertiesProvider propertiesProvider = PropertiesProviderAccess.getInstance();

        if (propertiesProvider.getRemoteAppType() == PropertiesProvider.RemoteAppType.UNSUPPORTED) {
            e.getPresentation().setEnabledAndVisible(false);
            return;
        }

        // TODO check if file under VCS

        e.getPresentation().setEnabledAndVisible(true);
    }


}
