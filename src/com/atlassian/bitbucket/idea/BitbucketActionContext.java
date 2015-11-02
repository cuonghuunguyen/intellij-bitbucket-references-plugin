package com.atlassian.bitbucket.idea;

import com.atlassian.bitbucket.idea.components.VcsContextProvider;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.DataContext;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;

public class BitbucketActionContext {
    private final AnActionEvent actionEvent;
    private final BitbucketUriBuilder bitbucketUriBuilder;
    private final DataContext dataContext;
    private final VirtualFile file;
    private final Project project;
    private final VcsContextProvider vcsContextProvider;

    public BitbucketActionContext(
            AnActionEvent actionEvent,
            BitbucketUriBuilder bitbucketUriBuilder,
            DataContext dataContext,
            VirtualFile file,
            Project project,
            VcsContextProvider vcsContextProvider) {
        this.actionEvent = actionEvent;
        this.bitbucketUriBuilder = bitbucketUriBuilder;
        this.dataContext = dataContext;
        this.file = file;
        this.project = project;
        this.vcsContextProvider = vcsContextProvider;
    }

    public AnActionEvent getActionEvent() {
        return actionEvent;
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

    public VcsContextProvider getVcsContextProvider() {
        return vcsContextProvider;
    }
}
