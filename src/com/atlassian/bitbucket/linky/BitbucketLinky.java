package com.atlassian.bitbucket.linky;

import com.atlassian.bitbucket.idea.LinesSelection;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

import java.net.URI;
import java.util.List;

public interface BitbucketLinky {

    @NotNull
    URI getCommitViewUri(String commitReference);

    /**
     * @return {@link URI} to the source view of current branch/commit of the repository
     */
    @NotNull
    URI getSourceViewUri();

    /**
     * @return {@link URI} to the source view of current branch/commit of the provided file
     */
    @NotNull
    URI getSourceViewUri(@NotNull VirtualFile file);

    /**
     * @return {@link URI} to the source view selected lines of current branch/commit of the provided file
     */
    @NotNull
    URI getSourceViewUri(@NotNull VirtualFile file, @NotNull List<LinesSelection> linesSelections);
}
