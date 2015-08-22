package com.atlassian.bitbucket.idea.actions;

import com.intellij.openapi.ide.CopyPasteManager;
import com.intellij.openapi.project.Project;
import org.jetbrains.annotations.NotNull;

import java.awt.datatransfer.StringSelection;
import java.net.URI;

public class CopyBitbucketFileReferenceAction extends AbstractBitbucketFileReferenceAction {

    public CopyBitbucketFileReferenceAction() {
        super("Copy Bitbucket Reference", "Copy reference to Source view of current file on Bitbucket");
    }

    @Override
    public void performActionWithUri(@NotNull Project project, URI uri) {
        String toCopy = uri.toString();
        CopyPasteManager.getInstance().setContents(new StringSelection(toCopy));
        setStatusBarText(project, toCopy + " has been copied");
    }
}
