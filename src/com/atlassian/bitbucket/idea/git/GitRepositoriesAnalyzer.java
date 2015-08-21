package com.atlassian.bitbucket.idea.git;

import com.atlassian.bitbucket.idea.BitbucketRemoteInfo;
import com.atlassian.bitbucket.idea.server.BitbucketServerCheckerImpl;
import com.google.common.base.Function;
import com.google.common.base.Functions;
import com.google.common.base.Predicates;
import com.google.common.collect.Collections2;
import com.google.common.collect.FluentIterable;
import com.google.common.collect.Lists;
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

public class GitRepositoriesAnalyzer implements VcsRepositoriesAnalyzer {
    public static final String MOST_COMMON_DEFAULT_BRANCH = "master";
    private final GitVcs git;
    private final GitRepositoryManager gitRepoManager;
    private final ProjectLevelVcsManager vcsManager;
    private BitbucketGitUrlAnalyzer urlAnalyzer;

    public GitRepositoriesAnalyzer(Project project) {
        this.git = GitVcs.getInstance(project);
        this.gitRepoManager = GitUtil.getRepositoryManager(project);
        this.vcsManager = ProjectLevelVcsManager.getInstance(project);
        this.urlAnalyzer = new BitbucketGitUrlAnalyzer(new BitbucketServerCheckerImpl());
    }

    @NotNull
    @Override
    public Map<VirtualFile, BitbucketRemoteInfo> discoverBitbucketRemotes() {
        if (git == null || vcsManager == null) {
            return Collections.emptyMap();
        }

        return FluentIterable.from(Arrays.asList(vcsManager.getRootsUnderVcs(git)))
                .toMap(Functions.compose(
                                new Function<List<GitRemote>, BitbucketRemoteInfo>() {
                                    @Override
                                    public BitbucketRemoteInfo apply(List<GitRemote> gitRemotes) {
                                        for (GitRemote gitRemote : gitRemotes) {
                                            BitbucketRemoteInfo info = Functions.compose(
                                                    findBitbucketUrl(), urlsOfGitRemote()
                                            ).apply(gitRemote);
                                            if (info != null) {
                                                return info;
                                            }
                                        }
                                        return null;
                                    }
                                },
                                remotesOfVcsRoot()
                        )
                );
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

                        ArrayList<GitRemote> sortedRemotes = Lists.<GitRemote>newArrayList();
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
