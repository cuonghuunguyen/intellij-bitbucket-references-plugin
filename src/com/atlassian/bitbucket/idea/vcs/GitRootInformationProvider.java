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

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.atlassian.bitbucket.idea.vcs.VcsInfo.Hosting.CLOUD;
import static com.atlassian.bitbucket.idea.vcs.VcsInfo.Hosting.SERVER;
import static com.atlassian.bitbucket.idea.vcs.VcsInfo.Type.GIT;

public class GitRootInformationProvider implements VcsRootInformationProvider, VcsListener {
    private static final String BITBUCKET_CLOUD_HOST = "bitbucket.org";
    private static final Pattern BITBUCKET_SERVER_PATH_PATTERN = Pattern.compile("(/scm)?/(.*)/(.*)\\.git");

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

        String gitRemoteUrl = gitRemote.getFirstUrl();
        return guessHttpRepositoryUrl(gitRemoteUrl);
    }

    private VcsInfo guessHttpRepositoryUrl(String remoteUrl) {
        // TODO another workaround?
        if (remoteUrl.startsWith("git@")) {
            remoteUrl = "ssh://" + remoteUrl;
        }

        URI remoteUri;
        try {
            remoteUri = URI.create(remoteUrl);
        } catch (IllegalArgumentException e) {
            return VcsInfo.UNSUPPORTED;
        }

        String host = remoteUri.getHost();
        String path = remoteUri.getPath();

        // host is null for Bitbucket Cloud SSH URLs
        if (host == null) {
            String authority = remoteUri.getAuthority();
            if (authority != null && authority.toLowerCase().contains(BITBUCKET_CLOUD_HOST)) {
                String hierarchy = authority.substring(authority.lastIndexOf(":") + 1);
                return new VcsInfo(CLOUD, GIT, createBitbucketCloudUrl("/" + hierarchy + path));
            }
            return VcsInfo.UNSUPPORTED;
        }

        if (BITBUCKET_CLOUD_HOST.equalsIgnoreCase(host)) {
            return new VcsInfo(CLOUD, GIT, createBitbucketCloudUrl(path));
        }

        URI serverBaseUri = BitbucketServerChecker.getBitbucketServerUriIfExists(host);
        if (serverBaseUri != null) {
            Matcher matcher = BITBUCKET_SERVER_PATH_PATTERN.matcher(path);
            if (matcher.matches()) {
                return new VcsInfo(SERVER, GIT, createBitbucketServerUrl(serverBaseUri, matcher.group(2), matcher.group(3)));
            }
        }

        return VcsInfo.UNSUPPORTED;
    }

    private String createBitbucketCloudUrl(String repoPath) {
        try {
            return new URI("https", BITBUCKET_CLOUD_HOST, repoPath, null).toString();
        } catch (URISyntaxException e) {
            throw new RuntimeException("Failed to create Bitbucket Cloud URL for repository path '" + repoPath + "'", e);
        }
    }

    private String createBitbucketServerUrl(URI serverBaseUri, String projectKey, String repoSlug) {
        String path = String.format("/projects/%s/repos/%s/browse", projectKey, repoSlug);
        try {
            return new URI(serverBaseUri.getScheme(), serverBaseUri.getHost(), path, null).toString();
        } catch (URISyntaxException e) {
            throw new RuntimeException(
                    String.format("Failed to create Bitbucket Server URI based on server URI '%s' and path '%s'", serverBaseUri, path),
                    e
            );
        }
    }
}
