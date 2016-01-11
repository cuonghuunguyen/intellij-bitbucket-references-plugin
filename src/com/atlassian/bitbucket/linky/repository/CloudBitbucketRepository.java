package com.atlassian.bitbucket.linky.repository;

import com.atlassian.bitbucket.idea.LinesSelection;
import com.atlassian.bitbucket.linky.util.LinkyUtil;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

import java.net.URI;
import java.util.List;

import static java.util.Collections.emptyList;

public class CloudBitbucketRepository extends AbstractBitbucketRepository<CloudBitbucketRepository.Builder> {
    private static final String SOURCE_VIEW_RELATIVE_PATH = "src";
    private static final String COMMITS_VIEW_RELATIVE_PATH = "commits";

    public CloudBitbucketRepository(Builder builder) {
        super(builder);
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
        String prefix = String.format("#%s-", file.getName());
        String linesUriSuffix = linesSelections.isEmpty() ? "" : LinkyUtil.collectLinesSelections(linesSelections, prefix, ",", ":");

        return uri.resolve(String.format("%s/%s/%s%s", SOURCE_VIEW_RELATIVE_PATH, vcsRef, getRelativeFilePath(file), linesUriSuffix));
    }

    public static class Builder extends AbstractBitbucketRepository.Builder<Builder> {

        protected Builder(@NotNull VirtualFile rootDirectory) {
            super(rootDirectory);
        }

        @NotNull
        public CloudBitbucketRepository build() {
            return new CloudBitbucketRepository(this);
        }

        @Override
        protected Builder self() {
            return this;
        }
    }
}
