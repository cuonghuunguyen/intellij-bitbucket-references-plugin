package com.atlassian.bitbucket.idea;

import com.atlassian.bitbucket.idea.vcs.GitRootInformationProvider;
import com.intellij.openapi.components.AbstractProjectComponent;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vcs.AbstractVcs;
import com.intellij.openapi.vcs.ProjectLevelVcsManager;
import com.intellij.openapi.vcs.VcsType;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.util.messages.MessageBus;
import git4idea.GitVcs;
import org.jetbrains.annotations.NotNull;
import org.zmlx.hg4idea.HgVcs;

public class ProjectPropertiesProvider extends AbstractProjectComponent {

    private final ProjectLevelVcsManager vcsManager;
    private final GitVcs git;
    private final HgVcs hg;

    private final GitRootInformationProvider gitRootInformationProvider;

    public ProjectPropertiesProvider(Project project) {
        super(project);
        gitRootInformationProvider = new GitRootInformationProvider(myProject);

        vcsManager = ProjectLevelVcsManager.getInstance(myProject);
        git = GitVcs.getInstance(myProject);
        hg = HgVcs.getInstance(myProject);
    }

    @Override
    public void initComponent() {
        MessageBus messageBus = myProject.getMessageBus();
        messageBus.connect().subscribe(ProjectLevelVcsManager.VCS_CONFIGURATION_CHANGED, gitRootInformationProvider);
        // TODO add HG
    }

    @NotNull
    @Override
    public String getComponentName() {
        return "BitbucketReferencePropertiesProviderComponent";
    }

    public String getRemoteUrlForFile(VirtualFile file) {
        VirtualFile root = vcsManager.getVcsRootFor(file);


        AbstractVcs vcs = vcsManager.getVcsFor(file);
        if (vcs.getType() == VcsType.distributed) {
            if (vcs instanceof GitVcs) {
                // TODO
            } else if (vcs instanceof HgVcs) {
                // TODO
            }
        }
        return null;
    }

}
