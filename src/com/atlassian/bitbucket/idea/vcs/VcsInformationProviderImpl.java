package com.atlassian.bitbucket.idea.vcs;

import com.intellij.openapi.components.AbstractProjectComponent;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vcs.AbstractVcs;
import com.intellij.openapi.vcs.ProjectLevelVcsManager;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.vcsUtil.VcsUtil;
import org.jetbrains.annotations.NotNull;

public class VcsInformationProviderImpl extends AbstractProjectComponent implements VcsInformationProvider {

    private final ProjectLevelVcsManager vcsManager;

    public VcsInformationProviderImpl(Project project) {
        super(project);
        this.vcsManager = ProjectLevelVcsManager.getInstance(project);
    }

    @NotNull
    @Override
    public VcsInfo getVcsInformationForFile(VirtualFile file) {
        VirtualFile root = vcsManager.getVcsRootFor(file);
        if (root == null || !AbstractVcs.fileInVcsByFileStatus(myProject, VcsUtil.getFilePath(file))) {
            return VcsInfo.UNSUPPORTED;
        }

        VcsRootInformationProvider vcsRootInformationProvider = myProject.getComponent(VcsRootInformationProvider.class);
        return vcsRootInformationProvider.getVcsInformationForRoot(root);
    }
}
