package com.atlassian.bitbucket.linky.discovery.hg;

import com.atlassian.bitbucket.linky.discovery.VcsRemoteAnalyzer;
import com.atlassian.bitbucket.linky.discovery.VcsRepositoryDiscoverer;
import com.atlassian.bitbucket.linky.repository.BitbucketRepository;
import com.atlassian.bitbucket.linky.util.Optionals;
import com.intellij.openapi.vcs.ProjectLevelVcsManager;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;
import org.zmlx.hg4idea.HgVcs;
import org.zmlx.hg4idea.repo.HgConfig;
import org.zmlx.hg4idea.repo.HgRepository;
import org.zmlx.hg4idea.repo.HgRepositoryManager;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import static java.util.Collections.emptyList;
import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toList;

public class HgRepositoryDiscoverer implements VcsRepositoryDiscoverer {

    private final HgVcs hg;
    private final HgRepositoryManager hgRepoManager;
    private final ProjectLevelVcsManager vcsManager;
    private final VcsRemoteAnalyzer vcsRemoteAnalyzer;

    public HgRepositoryDiscoverer(@NotNull HgVcs hg,
                                  @NotNull HgRepositoryManager hgRepoManager,
                                  @NotNull ProjectLevelVcsManager vcsManager,
                                  @NotNull VcsRemoteAnalyzer vcsRemoteAnalyzer) {
        this.hg = requireNonNull(hg, "hg");
        this.hgRepoManager = requireNonNull(hgRepoManager, "hgRepoManager");
        this.vcsManager = requireNonNull(vcsManager, "vcsManager");
        this.vcsRemoteAnalyzer = requireNonNull(vcsRemoteAnalyzer, "vcsRemoteAnalyzer");
    }

    @NotNull
    @Override
    public Map<VirtualFile, BitbucketRepository> discoverBitbucketRepositories() {
        return Arrays.stream(vcsManager.getRootsUnderVcs(hg))
                .map(root -> remotesOfVcsRoot(root).stream()
                        .map(remote -> vcsRemoteAnalyzer.bitbucketRepositoryFor(root, remote))
                        .flatMap(Optionals::toStream)
                        .findFirst()) // TODO support multiple Bitbucket remotes
                .flatMap(Optionals::toStream)
                .collect(Collectors.toMap(BitbucketRepository::getRootDirectory, identity()));
    }

    private List<String> remotesOfVcsRoot(VirtualFile root) {
        HgRepository hgRepo = hgRepoManager.getRepositoryForRoot(root);
        if (hgRepo == null) {
            return emptyList();
        }

        HgConfig repoConfig = hgRepo.getRepositoryConfig();
        String mainRemote = repoConfig.getDefaultPath();

        return repoConfig.getPaths().stream()
                .sorted((path1, path2) ->
                        // move main remote to the beginning, do not reorder other remotes
                        Optional.ofNullable(mainRemote)
                                .map(main -> main.equals(path1) ? -1 : (main.equals(path2) ? 1 : 0))
                                .orElse(0))
                .collect(toList());
    }
}
