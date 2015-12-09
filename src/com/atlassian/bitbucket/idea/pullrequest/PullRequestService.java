package com.atlassian.bitbucket.idea.pullrequest;

import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * IntelliJ project service for Pull Request
 */
public interface PullRequestService {

    /**
     * @return relative path to the file from root of the project
     */
    @NotNull
    String resolveRelativePath(VirtualFile virtualFile);

    @Nullable
    PullRequest getActivePullRequest();
}
