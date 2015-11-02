package com.atlassian.bitbucket.idea;

import com.atlassian.bitbucket.idea.components.BitbucketUriBuilderProvider;
import com.atlassian.bitbucket.idea.components.VcsContextProvider;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.actionSystem.DataContext;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vcs.AbstractVcs;
import com.intellij.openapi.vcs.ProjectLevelVcsManager;
import com.intellij.openapi.vfs.VirtualFile;

public class BitbucketActionContext {
    private final BitbucketUriBuilder bitbucketUriBuilder;
    private final DataContext dataContext;
    private final VirtualFile file;
    private final Project project;
    private final AbstractVcs vcs;
    private final VcsContextProvider vcsContextProvider;

    public BitbucketActionContext(
            BitbucketUriBuilder bitbucketUriBuilder,
            DataContext dataContext,
            VirtualFile file,
            Project project,
            AbstractVcs vcs,
            VcsContextProvider vcsContextProvider) {
        this.bitbucketUriBuilder = bitbucketUriBuilder;
        this.dataContext = dataContext;
        this.file = file;
        this.project = project;
        this.vcs = vcs;
        this.vcsContextProvider = vcsContextProvider;
    }

    public static BitbucketActionContext create(AnActionEvent e) {
        Project project = requireNonNull(e.getProject(), "Project not defined");

        DataContext dataContext = e.getDataContext();
        VirtualFile file = requireNonNull(CommonDataKeys.VIRTUAL_FILE.getData(dataContext), "Virtual file not defined");

        AbstractVcs vcs = requireNonNull(ProjectLevelVcsManager.getInstance(project).getVcsFor(file), "VCS not detected for selected file");

        BitbucketUriBuilder uriBuilder = requireNonNull(getBitbucketUriBuilder(project, file), "Failed to get Bitbucket URI builder");
        VcsContextProvider vcsContextProvider = requireNonNull(project.getComponent(VcsContextProvider.class), "No VCS context defined");

        return new BitbucketActionContext(uriBuilder, dataContext, file, project, vcs, vcsContextProvider);
    }

    private static BitbucketUriBuilder getBitbucketUriBuilder(Project project, VirtualFile file) {
        BitbucketUriBuilderProvider uriBuilderProvider = project.getComponent(BitbucketUriBuilderProvider.class);
        return uriBuilderProvider.getBitbucketUriBuilder(file);
    }

    public BitbucketUriBuilder getUriBuilder() {
        return bitbucketUriBuilder;
    }

    public DataContext getDataContext() {
        return dataContext;
    }

    public VirtualFile getFile() {
        return file;
    }

    public Project getProject() {
        return project;
    }

    public AbstractVcs getVcs() {
        return vcs;
    }

    public VcsContextProvider getVcsContextProvider() {
        return vcsContextProvider;
    }

    private static <T> T requireNonNull(T obj, String message) {
        if (obj == null) {
            throw new NullPointerException(message);
        }
        return obj;
    }
}
