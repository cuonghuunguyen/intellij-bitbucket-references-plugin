package com.atlassian.bitbucket.idea.vcs;

import com.atlassian.bitbucket.idea.BitbucketRemoteInfo;
import com.atlassian.bitbucket.idea.server.BitbucketServerCheckerImpl;
import com.google.common.base.Function;
import com.google.common.base.Functions;
import com.google.common.base.Predicates;
import com.google.common.collect.Collections2;
import com.google.common.collect.Lists;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vcs.ProjectLevelVcsManager;
import com.intellij.openapi.vfs.VirtualFile;
import git4idea.GitLocalBranch;
import git4idea.GitUtil;
import git4idea.GitVcs;
import git4idea.repo.GitBranchTrackInfo;
import git4idea.repo.GitRemote;
import git4idea.repo.GitRepository;
import git4idea.repo.GitRepositoryManager;
import org.jetbrains.annotations.NotNull;

import java.util.*;

import static com.atlassian.bitbucket.idea.Constants.LOGGER_NAME;

public class GitRepositoriesAnalyzer implements VcsRepositoriesAnalyzer {
    public static final String MOST_COMMON_DEFAULT_BRANCH = "master";

    private static final Logger log = Logger.getInstance(LOGGER_NAME);

    private final GitVcs git;
    private final GitRepositoryManager gitRepoManager;
    private final ProjectLevelVcsManager vcsManager;
    private GitBitbucketUrlAnalyzer urlAnalyzer;

    public GitRepositoriesAnalyzer(Project project) {
        this.git = GitVcs.getInstance(project);
        this.gitRepoManager = GitUtil.getRepositoryManager(project);
        this.vcsManager = ProjectLevelVcsManager.getInstance(project);
        this.urlAnalyzer = new GitBitbucketUrlAnalyzer(new BitbucketServerCheckerImpl());
    }

    @NotNull
    @Override
    public Map<VirtualFile, BitbucketRemoteInfo> discoverBitbucketRemotes() {
        if (git == null || vcsManager == null) {
            log.debug("No git VCS root and/or VCS manager defined");
            return Collections.emptyMap();
        }

        HashMap<VirtualFile, BitbucketRemoteInfo> remoteInfos = new HashMap<VirtualFile, BitbucketRemoteInfo>();
        for (VirtualFile root : Arrays.asList(vcsManager.getRootsUnderVcs(git))) {
            List<GitRemote> remotes = remotesOfVcsRoot().apply(root);
            if (remotes == null) {
                log.debug("No git remotes defined in the repository");
                return Collections.emptyMap();
            }
            for (GitRemote remote : remotes) {
                BitbucketRemoteInfo info = Functions.compose(findBitbucketUrl(), urlsOfGitRemote()).apply(remote);
                if (info != null) {
                    remoteInfos.put(root, info);
                    break;
                }
            }
        }

        if (remoteInfos.isEmpty()) {
            log.debug("No remote Bitbucket git repositories found in the project");
        } else {
            log.debug(String.format("Found following remote Bitbucket git repositories for the project: %s", remoteInfos));
        }
        return remoteInfos;
    }

    @NotNull
    @Override
    public String getCurrentBranchNameOfRepositoryWithVcsRoot(VirtualFile root) {
        GitRepository repo = repositoryOfVcsRoot().apply(root);
        if (repo == null) {
            return MOST_COMMON_DEFAULT_BRANCH;
        }
        GitLocalBranch currentBranch = repo.getCurrentBranch();
        if (currentBranch == null) {
            return MOST_COMMON_DEFAULT_BRANCH;
        }
        return currentBranch.getName();
    }


    private Function<VirtualFile, List<GitRemote>> remotesOfVcsRoot() {
        return Functions.compose(
                new Function<GitRepository, List<GitRemote>>() {
                    @Override
                    public List<GitRemote> apply(GitRepository repository) {
                        if (repository == null) {
                            return Collections.emptyList();
                        }

                        Collection<GitRemote> remotes = repository.getRemotes();
                        if (remotes.isEmpty()) {
                            return Collections.emptyList();
                        }

                        GitRemote mainRemote;

                        GitBranchTrackInfo trackInfo = GitUtil.getTrackInfoForCurrentBranch(repository);
                        if (trackInfo != null) {
                            mainRemote = trackInfo.getRemote();
                        } else {
                            GitRemote origin = GitUtil.getDefaultRemote(remotes);
                            if (origin != null) {
                                mainRemote = origin;
                            } else {
                                mainRemote = remotes.iterator().next();
                            }
                        }

                        ArrayList<GitRemote> sortedRemotes = Lists.newArrayList();
                        sortedRemotes.add(mainRemote);
                        sortedRemotes.addAll(Collections2.filter(remotes, Predicates.not(Predicates.equalTo(mainRemote))));

                        return sortedRemotes;
                    }
                },
                repositoryOfVcsRoot()
        );
    }

    @NotNull
    private Function<VirtualFile, GitRepository> repositoryOfVcsRoot() {
        return new Function<VirtualFile, GitRepository>() {
            @Override
            public GitRepository apply(VirtualFile root) {
                return gitRepoManager.getRepositoryForRoot(root);
            }
        };
    }

    private Function<GitRemote, List<String>> urlsOfGitRemote() {
        return new Function<GitRemote, List<String>>() {
            @Override
            public List<String> apply(GitRemote remotes) {
                return remotes.getUrls();
            }
        };
    }

    private Function<List<String>, BitbucketRemoteInfo> findBitbucketUrl() {
        return new Function<List<String>, BitbucketRemoteInfo>() {
            @Override
            public BitbucketRemoteInfo apply(List<String> urls) {
                for (String url : urls) {
                    BitbucketRemoteInfo info = urlAnalyzer.getRemoteInfo(url);
                    if (info != null) {
                        return info;
                    }
                }
                return null;
            }
        };
    }
}
