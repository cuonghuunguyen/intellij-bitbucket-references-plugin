package com.atlassian.bitbucket.idea.vcs;

import com.atlassian.bitbucket.idea.BitbucketRemoteInfo;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

public interface VcsRepositoriesAnalyzer {
    @NotNull
    Map<VirtualFile, BitbucketRemoteInfo> discoverBitbucketRemotes();

    @NotNull
    String getCurrentBranchNameOfRepositoryWithVcsRoot(VirtualFile root);
}
