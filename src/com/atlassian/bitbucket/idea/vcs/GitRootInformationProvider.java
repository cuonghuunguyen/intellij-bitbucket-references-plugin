package com.atlassian.bitbucket.idea.vcs;

import com.intellij.openapi.project.Project;
import com.intellij.openapi.vcs.ProjectLevelVcsManager;
import com.intellij.openapi.vcs.VcsListener;
import com.intellij.openapi.vfs.VirtualFile;
import git4idea.GitUtil;
import git4idea.GitVcs;
import git4idea.repo.GitBranchTrackInfo;
import git4idea.repo.GitRemote;
import git4idea.repo.GitRepository;
import git4idea.repo.GitRepositoryManager;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

public class GitRootInformationProvider implements VcsRootInformationProvider, VcsListener {

    private final GitVcs git;
    private final Project project;
    private final AtomicReference<Map<VirtualFile, GitRemote>> remotesReference;
    private final ProjectLevelVcsManager vcsManager;

    public GitRootInformationProvider(Project project) {
        git = GitVcs.getInstance(project);
        this.project = project;
        this.remotesReference = new AtomicReference<Map<VirtualFile, GitRemote>>(Collections.<VirtualFile, GitRemote>emptyMap());
        this.vcsManager = ProjectLevelVcsManager.getInstance(project);
    }

    private static GitRemote getCurrentOrDefaultRemote(@NotNull GitRepository repository) {
        Collection<GitRemote> remotes = repository.getRemotes();
        if (remotes.isEmpty()) {
            return null;
        }

        GitBranchTrackInfo trackInfo = GitUtil.getTrackInfoForCurrentBranch(repository);
        if (trackInfo != null) {
            return trackInfo.getRemote();
        } else {
            GitRemote origin = GitUtil.getDefaultRemote(remotes);
            if (origin != null) {
                return origin;
            } else {
                return remotes.iterator().next();
            }
        }
    }

    @Override
    public void directoryMappingChanged() {
        Map<VirtualFile, GitRemote> oldRemotes = remotesReference.get();
        Map<VirtualFile, GitRemote> newRemotes = new HashMap<VirtualFile, GitRemote>();
        for (VirtualFile root : vcsManager.getRootsUnderVcs(git)) {
            GitRepositoryManager grm = GitUtil.getRepositoryManager(project);
            GitRepository repo = grm.getRepositoryForRoot(root);
            if (repo == null) {
                continue;
            }

            GitRemote remote = getCurrentOrDefaultRemote(repo);
            if (remote == null) {
                continue;
            }

            newRemotes.put(root, remote);
        }
        remotesReference.compareAndSet(oldRemotes, newRemotes);
    }

    @NotNull
    public VcsInfo getVcsInformationForRoot(VirtualFile root) {
        Map<VirtualFile, GitRemote> remotes = remotesReference.get();
        GitRemote gitRemote = remotes.get(root);
        if (gitRemote == null) {
            return VcsInfo.UNSUPPORTED;
        }

        String url = gitRemote.getFirstUrl();
        // TODO analyze url
        return new VcsInfo(VcsInfo.Hosting.SERVER, VcsInfo.Type.GIT, url);
    }
}
