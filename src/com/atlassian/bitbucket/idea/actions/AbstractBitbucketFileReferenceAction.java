package com.atlassian.bitbucket.idea.actions;

import com.atlassian.bitbucket.idea.BitbucketActionContext;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

import java.net.URI;

public abstract class AbstractBitbucketFileReferenceAction extends AbstractBitbucketReferenceAction {

    @Override
    protected void performActionWithContext(BitbucketActionContext context) {
        VirtualFile file = context.getFile();
        String vcsBranchName = context.getVcsContextProvider().getCurrentVcsBranchName(file);
        URI linkUri = getUriToFileSourceView(
                context.getUriBuilder(),
                file,
                CommonDataKeys.EDITOR.getData(context.getDataContext()),
                vcsBranchName
        );

        performActionWithUri(context.getProject(), linkUri);
    }

    protected abstract void performActionWithUri(@NotNull Project project, URI uri);
}
