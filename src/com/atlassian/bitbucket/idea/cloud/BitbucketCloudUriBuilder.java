package com.atlassian.bitbucket.idea.cloud;

import com.atlassian.bitbucket.idea.BitbucketUriBuilder;
import com.atlassian.bitbucket.idea.LinesSelection;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.URI;
import java.util.List;

// TODO
public class BitbucketCloudUriBuilder implements BitbucketUriBuilder {
    private final URI baseRepositoryUri;
    private final VirtualFile rootDirectory;

    public BitbucketCloudUriBuilder(URI baseRepositoryUri, VirtualFile rootDirectory) {
        this.baseRepositoryUri = baseRepositoryUri;
        this.rootDirectory = rootDirectory;
    }

    @Nullable
    @Override
    public URI sourceView() {
        throw new UnsupportedOperationException();
    }

    @Nullable
    @Override
    public URI sourceViewOfFile(@NotNull VirtualFile file) {
        throw new UnsupportedOperationException();
    }

    @Nullable
    @Override
    public URI sourceViewOfFileWithSelectedLines(@NotNull VirtualFile file, @NotNull List<LinesSelection> linesSelections) {
        throw new UnsupportedOperationException();
    }
}
