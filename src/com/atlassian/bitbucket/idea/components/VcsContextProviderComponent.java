package com.atlassian.bitbucket.idea.components;

import com.atlassian.bitbucket.idea.vcs.GitRepositoriesAnalyzer;
import com.atlassian.bitbucket.idea.vcs.HgRepositoriesAnalyzer;
import com.atlassian.bitbucket.idea.vcs.VcsRepositoriesAnalyzer;
import com.intellij.openapi.components.AbstractProjectComponent;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vcs.AbstractVcs;
import com.intellij.openapi.vcs.ProjectLevelVcsManager;
import com.intellij.openapi.vfs.VirtualFile;
import git4idea.GitVcs;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.zmlx.hg4idea.HgVcs;

import java.util.HashMap;
import java.util.Map;

public class VcsContextProviderComponent extends AbstractProjectComponent implements VcsContextProvider {
    private final ProjectLevelVcsManager vcsManager;
    private final Map<String, VcsRepositoriesAnalyzer> analyzers;

    protected VcsContextProviderComponent(Project project) {
        super(project);
        analyzers = new HashMap<String, VcsRepositoriesAnalyzer>();
        GitRepositoriesAnalyzer gitRepositoriesAnalyzer = createGitRepositoriesAnalyzer(project);
        if (gitRepositoriesAnalyzer != null) {
            analyzers.put(GitVcs.NAME, gitRepositoriesAnalyzer);
        }
        HgRepositoriesAnalyzer hgRepositoriesAnalyzer = createHgRepositoriesAnalyzer(project);
        if (hgRepositoriesAnalyzer != null) {
            analyzers.put(HgVcs.VCS_NAME, hgRepositoriesAnalyzer);
        }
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

    @Nullable
    private GitRepositoriesAnalyzer createGitRepositoriesAnalyzer(Project project) {
        try {
            Class.forName("git4idea.commands.Git");

            return new GitRepositoriesAnalyzer(project);
        } catch (ClassNotFoundException e) {
            return null;
        }

    }

    @Nullable
    private HgRepositoriesAnalyzer createHgRepositoriesAnalyzer(Project project) {
        try {
            Class.forName("org.zmlx.hg4idea.HgVcs");

            return new HgRepositoriesAnalyzer(project);
        } catch (ClassNotFoundException e) {
            return null;
        }

    }
}
