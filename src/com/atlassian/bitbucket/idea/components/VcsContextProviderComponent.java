package com.atlassian.bitbucket.idea.components;

import com.atlassian.bitbucket.idea.vcs.GitRepositoriesAnalyzer;
import com.atlassian.bitbucket.idea.vcs.HgRepositoriesAnalyzer;
import com.atlassian.bitbucket.idea.vcs.VcsRepositoriesAnalyzer;
import com.google.common.collect.ImmutableMap;
import com.intellij.openapi.components.AbstractProjectComponent;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vcs.AbstractVcs;
import com.intellij.openapi.vcs.ProjectLevelVcsManager;
import com.intellij.openapi.vfs.VirtualFile;
import git4idea.GitVcs;
import org.jetbrains.annotations.NotNull;
import org.zmlx.hg4idea.HgVcs;

import java.util.Map;

public class VcsContextProviderComponent extends AbstractProjectComponent implements VcsContextProvider {
    private final ProjectLevelVcsManager vcsManager;
    private final Map<String, ? extends VcsRepositoriesAnalyzer> analyzers;

    protected VcsContextProviderComponent(Project project) {
        super(project);
        analyzers = ImmutableMap.of(
                HgVcs.VCS_NAME, new HgRepositoriesAnalyzer(project),
                GitVcs.NAME, new GitRepositoriesAnalyzer(project));
        this.vcsManager = ProjectLevelVcsManager.getInstance(project);
    }

    @NotNull
    @Override
    public String getCurrentVcsBranchName(VirtualFile file) {
        AbstractVcs vcs = vcsManager.getVcsFor(file);
        if (vcs != null) {
            VcsRepositoriesAnalyzer vcsRepositoriesAnalyzer = analyzers.get(vcs.getName());
            if (vcsRepositoriesAnalyzer != null) {
                VirtualFile vcsRoot = vcsManager.getVcsRootFor(file);
                return vcsRepositoriesAnalyzer.getCurrentBranchNameOfRepositoryWithVcsRoot(vcsRoot);
            }
        }
        return "";
    }
}
