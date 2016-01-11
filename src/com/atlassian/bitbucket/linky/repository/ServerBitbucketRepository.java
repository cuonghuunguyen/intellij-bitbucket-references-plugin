package com.atlassian.bitbucket.linky.repository;

import com.atlassian.bitbucket.idea.LinesSelection;
import com.atlassian.bitbucket.linky.util.LinkyUtil;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

import java.net.URI;
import java.util.List;

import static java.util.Collections.emptyList;

public class ServerBitbucketRepository extends AbstractBitbucketRepository<ServerBitbucketRepository.Builder> {
    private static final String SOURCE_VIEW_RELATIVE_PATH = "browse";
    private static final String COMMITS_VIEW_RELATIVE_PATH = "commits";

    private ServerBitbucketRepository(AbstractBitbucketRepository.Builder builder) {
        super(builder);
    }

    public static ServerBitbucketRepository.Builder builder(VirtualFile rootDirectory) {
        return new ServerBitbucketRepository.Builder(rootDirectory);
    }

    @NotNull
    @Override
    public URI getCommitViewUri(String commitReference) {
        return uri.resolve(String.format("%s/%s", COMMITS_VIEW_RELATIVE_PATH, commitReference));
    }

    @NotNull
    @Override
    public URI getSourceViewUri() {
        return uri.resolve(SOURCE_VIEW_RELATIVE_PATH);
    }

    @NotNull
    @Override
    public URI getSourceViewUri(@NotNull VirtualFile file, @NotNull String commitReference) {
        return getSourceViewUri(file, emptyList(), commitReference);
    }

    @NotNull
    @Override
    public URI getSourceViewUri(@NotNull VirtualFile file, @NotNull List<LinesSelection> linesSelections, @NotNull String vcsRef) {
        String linesUriSuffix = LinkyUtil.collectLinesSelections(linesSelections, "#", ",", "-", "");

        return uri.resolve(String.format("%s/%s?at=%s%s", SOURCE_VIEW_RELATIVE_PATH, getRelativeFilePath(file), vcsRef, linesUriSuffix));
    }

    public static class Builder extends AbstractBitbucketRepository.Builder<Builder> {

        protected Builder(@NotNull VirtualFile rootDirectory) {
            super(rootDirectory);
        }

        @NotNull
        public ServerBitbucketRepository build() {
            return new ServerBitbucketRepository(this);
        }

        @Override
        protected Builder self() {
            return this;
        }
    }
}
