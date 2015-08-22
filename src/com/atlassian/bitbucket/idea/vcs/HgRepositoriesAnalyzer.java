package com.atlassian.bitbucket.idea.vcs;

import com.atlassian.bitbucket.idea.BitbucketRemoteInfo;
import com.google.common.base.Function;
import com.google.common.base.Functions;
import com.google.common.base.Predicates;
import com.google.common.collect.Collections2;
import com.google.common.collect.Lists;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vcs.ProjectLevelVcsManager;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;
import org.zmlx.hg4idea.HgVcs;
import org.zmlx.hg4idea.repo.HgConfig;
import org.zmlx.hg4idea.repo.HgRepository;
import org.zmlx.hg4idea.repo.HgRepositoryManager;
import org.zmlx.hg4idea.util.HgUtil;

import java.util.*;

public class HgRepositoriesAnalyzer implements VcsRepositoriesAnalyzer {
    public static final String MOST_COMMON_DEFAULT_BRANCH = "default";
    private final HgVcs hg;
    private final HgRepositoryManager hgRepoManager;
    private final ProjectLevelVcsManager vcsManager;
    private HgBitbucketUrlAnalyzer urlAnalyzer;

    public HgRepositoriesAnalyzer(Project project) {
        this.hg = HgVcs.getInstance(project);
        this.hgRepoManager = HgUtil.getRepositoryManager(project);
        this.vcsManager = ProjectLevelVcsManager.getInstance(project);
        this.urlAnalyzer = new HgBitbucketUrlAnalyzer();
    }

    @NotNull
    @Override
    public Map<VirtualFile, BitbucketRemoteInfo> discoverBitbucketRemotes() {
        if (hg == null || vcsManager == null) {
            return Collections.emptyMap();
        }

        HashMap<VirtualFile, BitbucketRemoteInfo> remoteInfos = new HashMap<VirtualFile, BitbucketRemoteInfo>();
        for (VirtualFile root : Arrays.asList(vcsManager.getRootsUnderVcs(hg))) {
            List<String> remotes = remotesOfVcsRoot().apply(root);
            BitbucketRemoteInfo info = findBitbucketUrl().apply(remotes);
            if (info != null) {
                remoteInfos.put(root, info);
                break;
            }
        }

        return remoteInfos;
    }

    @NotNull
    @Override
    public String getCurrentBranchNameOfRepositoryWithVcsRoot(VirtualFile root) {
        HgRepository repo = repositoryOfVcsRoot().apply(root);
        if (repo == null) {
            return MOST_COMMON_DEFAULT_BRANCH;
        }
        return repo.getCurrentBranch();
    }


    private Function<VirtualFile, List<String>> remotesOfVcsRoot() {
        return Functions.compose(
                new Function<HgRepository, List<String>>() {
                    @Override
                    public List<String> apply(HgRepository repository) {
                        if (repository == null) {
                            return Collections.emptyList();
                        }

                        HgConfig repoConfig = repository.getRepositoryConfig();
                        Collection<String> remotes = repoConfig.getPaths();
                        if (remotes.isEmpty()) {
                            return Collections.emptyList();
                        }

                        String mainRemote = repoConfig.getDefaultPath();

                        ArrayList<String> sortedRemotes = Lists.newArrayList();
                        sortedRemotes.add(mainRemote);
                        sortedRemotes.addAll(Collections2.filter(remotes, Predicates.not(Predicates.equalTo(mainRemote))));

                        return sortedRemotes;
                    }
                },
                repositoryOfVcsRoot()
        );
    }

    @NotNull
    private Function<VirtualFile, HgRepository> repositoryOfVcsRoot() {
        return new Function<VirtualFile, HgRepository>() {
            @Override
            public HgRepository apply(VirtualFile root) {
                return hgRepoManager.getRepositoryForRoot(root);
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
