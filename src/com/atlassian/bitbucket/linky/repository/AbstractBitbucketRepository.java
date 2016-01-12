package com.atlassian.bitbucket.linky.repository;

import com.atlassian.bitbucket.linky.hosting.Hosting;
import com.intellij.openapi.util.text.StringUtil;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

import java.net.URI;
import java.util.Optional;

import static java.util.Objects.requireNonNull;
import static java.util.Optional.empty;

public abstract class AbstractBitbucketRepository<B extends AbstractBitbucketRepository.Builder<B>>
        implements BitbucketRepository {
    protected final Hosting hosting;
    protected final VcsType vcsType;
    protected final Optional<String> name;
    protected final Optional<String> remoteName;
    protected final URI uri;
    protected final VirtualFile rootDirectory;

    protected AbstractBitbucketRepository(Builder<B> builder) {
        // TODO sanitize URIs
        hosting = requireNonNull(builder.hosting, "builder.hosting");
        vcsType = requireNonNull(builder.vcsType, "builder.vcsType");
        name = requireNonNull(builder.name, "builder.name");
        remoteName = requireNonNull(builder.remoteName, "builder.remoteName");
        uri = requireNonNull(builder.uri, "builder.uri");
        rootDirectory = requireNonNull(builder.rootDirectory, "builder.rootDirectory");
    }

    @NotNull
    public Hosting getHosting() {
        return hosting;
    }

    @NotNull
    @Override
    public VcsType getVcsType() {
        return vcsType;
    }

    @NotNull
    @Override
    public VirtualFile getRootDirectory() {
        return rootDirectory;
    }

    @NotNull
    @Override
    public Optional<String> getName() {
        return name;
    }

    @NotNull
    @Override
    public Optional<String> getRemoteName() {
        return remoteName;
    }

    @NotNull
    @Override
    public URI getUri() {
        return uri;
    }

    protected String getRelativeFilePath(VirtualFile file) {
        return StringUtil.trimStart(file.getPath(), rootDirectory.getPath());
    }

    public static abstract class Builder<B> {
        private final VirtualFile rootDirectory;

        private Hosting hosting;
        private Optional<String> name;
        private Optional<String> remoteName;
        private URI uri;
        private VcsType vcsType;

        protected Builder(@NotNull VirtualFile rootDirectory) {
            this.rootDirectory = requireNonNull(rootDirectory, "rootDirectory");
            this.name = empty();
            this.remoteName = empty();
        }

        @NotNull
        public B bitbucket(@NotNull Hosting hosting) {
            this.hosting = requireNonNull(hosting, "hosting");
            return self();
        }

        @NotNull
        public B name(@NotNull Optional<String> name) {
            this.name = requireNonNull(name, "name");
            return self();
        }

        @NotNull
        public B remoteName(@NotNull Optional<String> remoteName) {
            this.remoteName = requireNonNull(remoteName, "remoteName");
            return self();
        }

        @NotNull
        public B uri(@NotNull URI uri) {
            this.uri = requireNonNull(uri, "uri");
            return self();
        }

        @NotNull
        public B vcsType(@NotNull BitbucketRepository.VcsType vcsType) {
            this.vcsType = requireNonNull(vcsType, "vcsType");
            return self();
        }

        protected abstract B self();
    }
}
