package com.atlassian.bitbucket.idea.components;

import com.atlassian.bitbucket.idea.vcs.GitRepositoriesAnalyzer;
import com.intellij.openapi.components.AbstractProjectComponent;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vcs.ProjectLevelVcsManager;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

public class VcsContextProviderComponent extends AbstractProjectComponent implements VcsContextProvider {
    private final GitRepositoriesAnalyzer gitRepositoriesAnalyzer;
    private final ProjectLevelVcsManager vcsManager;

    protected VcsContextProviderComponent(Project project) {
        super(project);
        this.gitRepositoriesAnalyzer = new GitRepositoriesAnalyzer(project);
        this.vcsManager = ProjectLevelVcsManager.getInstance(project);
    }

    @NotNull
    @Override
    public String getCurrentVcsBranchName(VirtualFile file) {
        VirtualFile vcsRoot = vcsManager.getVcsRootFor(file);
        return gitRepositoriesAnalyzer.getCurrentBranchNameOfRepositoryWithVcsRoot(vcsRoot);
    }
}
