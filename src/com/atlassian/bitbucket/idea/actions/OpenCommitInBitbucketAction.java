package com.atlassian.bitbucket.idea.actions;

import com.atlassian.bitbucket.idea.BitbucketActionContext;
import com.intellij.ide.BrowserUtil;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vcs.annotate.FileAnnotation;
import com.intellij.openapi.vcs.annotate.LineNumberListener;
import com.intellij.openapi.vcs.history.VcsRevisionNumber;
import com.intellij.openapi.vcs.impl.UpToDateLineNumberProviderImpl;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.URI;

@SuppressWarnings("ComponentNotRegistered")
public class OpenCommitInBitbucketAction extends AbstractBitbucketReferenceAction implements LineNumberListener {

    private FileAnnotation myAnnotation;
    private int lineNumber = -1;

    public OpenCommitInBitbucketAction(FileAnnotation fileAnnotation) {
        super("Open Commit in Bitbucket", "Open selected Commit in Bitbucket");
        this.myAnnotation = fileAnnotation;
    }

    @Override
    public void consume(Integer integer) {
        lineNumber = integer;
    }

    private int getActualLineNumber(@Nullable Project project, @Nullable VirtualFile file, int lineNumber) {
        if (project == null || file == null) {
            return -1;
        }
        Document document = FileDocumentManager.getInstance().getDocument(file);
        if (document == null) {
            return -1;
        }
        return new UpToDateLineNumberProviderImpl(document, project).getLineNumber(lineNumber);
    }

    @Override
    protected void performActionWithContext(BitbucketActionContext context) {
        Project project = context.getProject();
        int actualLineNumber = getActualLineNumber(project, context.getFile(), lineNumber);
        if (actualLineNumber >= 0) {
            final VcsRevisionNumber revisionNumber = myAnnotation.getLineRevisionNumber(actualLineNumber);
            if (revisionNumber != null) {
                URI uri = context.getUriBuilder().commitView(prepareRevisionHash(revisionNumber));
                if (uri != null) {
                    BrowserUtil.browse(uri);
                    setStatusBarText(project, uri.toString() + " is now being opened in browser");
                }
            }
        }
    }

    private String prepareRevisionHash(VcsRevisionNumber vcsRevisionNumber) {
        String revision = vcsRevisionNumber.asString();
        // hg revision hash is prefixed with revision number separated by colon
        if (revision.contains(":")) {
            revision = revision.substring(revision.indexOf(":") + 1);
        }
        return revision;
    }

    @Override
    protected boolean shouldBeEnabled(@NotNull Project project, @NotNull VirtualFile file, @NotNull AnActionEvent e) {
        return super.shouldBeEnabled(project, file, e) && getActualLineNumber(project, file, lineNumber) >= 0;
    }
}
