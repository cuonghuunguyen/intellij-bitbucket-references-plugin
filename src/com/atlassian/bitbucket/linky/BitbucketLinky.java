package com.atlassian.bitbucket.linky;

import com.atlassian.bitbucket.idea.LinesSelection;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

import java.net.URI;
import java.util.List;

public interface BitbucketLinky {

    @NotNull
    URI getCommitViewUri(String commitReference);

    @NotNull
    URI getSourceViewUri();

    @NotNull
    URI getSourceViewUri(@NotNull VirtualFile file, @NotNull String commitReference);

    @NotNull
    URI getSourceViewUri(@NotNull VirtualFile file, @NotNull List<LinesSelection> linesSelections, @NotNull String vcsRef);
}
