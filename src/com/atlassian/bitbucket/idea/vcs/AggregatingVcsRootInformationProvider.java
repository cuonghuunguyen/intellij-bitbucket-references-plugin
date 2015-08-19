package com.atlassian.bitbucket.idea.vcs;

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

public class AggregatingVcsRootInformationProvider extends AbstractProjectComponent implements VcsRootInformationProvider {

    private final GitVcs git;
    private final GitRootInformationProvider gitRootInformationProvider;

    private final HgVcs hg;


    private final ProjectLevelVcsManager vcsManager;

    public AggregatingVcsRootInformationProvider(Project project) {
        super(project);
        git = GitVcs.getInstance(myProject);
        gitRootInformationProvider = new GitRootInformationProvider(myProject);

        hg = HgVcs.getInstance(myProject);


        vcsManager = ProjectLevelVcsManager.getInstance(myProject);
    }

    public static AggregatingVcsRootInformationProvider getInstance(@NotNull Project project) {
        return project.getComponent(AggregatingVcsRootInformationProvider.class);
    }

    @Override
    public void initComponent() {
        MessageBus messageBus = myProject.getMessageBus();
        messageBus.connect().subscribe(ProjectLevelVcsManager.VCS_CONFIGURATION_CHANGED, gitRootInformationProvider);
        // TODO register hg as well
    }

    @NotNull
    @Override
    public VcsInfo getVcsInformationForRoot(VirtualFile root) {
        AbstractVcs vcs = vcsManager.getVcsFor(root);
        if (vcs.getType() == VcsType.distributed) {
            if (vcs instanceof GitVcs) {
                return gitRootInformationProvider.getVcsInformationForRoot(root);
            } else if (vcs instanceof HgVcs) {
                // TODO
            }
        }
        return VcsInfo.UNSUPPORTED;
    }
}
