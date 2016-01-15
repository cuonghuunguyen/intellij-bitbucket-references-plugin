package com.atlassian.bitbucket.idea.actions;

import com.atlassian.bitbucket.idea.BitbucketActionContext;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vcs.AbstractVcs;
import com.intellij.openapi.vcs.diff.DiffProvider;
import com.intellij.openapi.vcs.history.VcsRevisionNumber;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;
import org.zmlx.hg4idea.HgRevisionNumber;
import org.zmlx.hg4idea.HgVcs;

import java.net.URI;

public abstract class AbstractBitbucketFileReferenceAction extends AbstractBitbucketReferenceAction {

    @Override
    protected void performActionWithContext(BitbucketActionContext context) {
        VirtualFile file = context.getFile();
        URI linkUri = getUriToFileSourceView(
                context.getUriBuilder(),
                file,
                CommonDataKeys.EDITOR.getData(context.getDataContext()),
                getVcsRef(context)
        );

        performActionWithUri(context.getProject(), linkUri);
    }

    protected abstract void performActionWithUri(@NotNull Project project, URI uri);

    private String getVcsRef(BitbucketActionContext context) {
        VirtualFile file = context.getFile();
        String vcsRef = null;

        AbstractVcs vcs = context.getVcs();
        DiffProvider diffProvider = vcs.getDiffProvider();
        if (diffProvider != null) {
            VcsRevisionNumber currentRevision = diffProvider.getCurrentRevision(file);
            if (currentRevision != null) {
                if (isHgAvailable() && HgVcs.VCS_NAME.equals(vcs.getName())) {
                    vcsRef = ((HgRevisionNumber) currentRevision).getChangeset();
                } else {
                    vcsRef = currentRevision.asString();
                }
            }
        }

        if (vcsRef == null) {
            vcsRef = context.getVcsContextProvider().getCurrentVcsBranchName(file);
        }

        return vcsRef;
    }

    private boolean isHgAvailable() {
        try {
            Class.forName("org.zmlx.hg4idea.HgVcs");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }

    }
}
