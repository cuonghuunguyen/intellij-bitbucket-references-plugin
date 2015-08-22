package com.atlassian.bitbucket.idea.actions;

import com.intellij.openapi.ide.CopyPasteManager;
import com.intellij.openapi.project.Project;
import org.jetbrains.annotations.NotNull;

import java.awt.datatransfer.StringSelection;
import java.net.URI;

public class CopyBitbucketFileReferenceAction extends AbstractBitbucketFileReferenceAction {
    @Override
    public void performActionWithUri(@NotNull Project project, URI uri) {
        String toCopy = uri.toString();
        CopyPasteManager.getInstance().setContents(new StringSelection(toCopy));
        setStatusBarText(project, toCopy + " has been copied");
    }
}
