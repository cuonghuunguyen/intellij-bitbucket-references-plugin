package com.atlassian.bitbucket.linky.repository;

import com.intellij.openapi.util.text.StringUtil;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

import java.net.URI;
import java.util.Optional;

import static java.util.Objects.requireNonNull;
import static java.util.Optional.empty;
import static java.util.Optional.of;

public abstract class AbstractBitbucketRepository<B extends AbstractBitbucketRepository.Builder<B>>
        implements BitbucketRepository {
    protected final Bitbucket bitbucket;
    protected final VcsType vcsType;
    protected final Optional<String> name;
    protected final Optional<String> remoteName;
    protected final Optional<URI> restUri;
    protected final URI uri;
    protected final VirtualFile rootDirectory;

    protected AbstractBitbucketRepository(Builder<B> builder) {
        // TODO sanitize URIs
        bitbucket = requireNonNull(builder.bitbucket, "builder.bitbucket");
        vcsType = requireNonNull(builder.vcsType, "builder.vcsType");
        name = requireNonNull(builder.name, "builder.name");
        remoteName = requireNonNull(builder.remoteName, "builder.remoteName");
        restUri = requireNonNull(builder.restUri, "builder.restUri");
        uri = requireNonNull(builder.uri, "builder.uri");
        rootDirectory = requireNonNull(builder.rootDirectory, "builder.rootDirectory");
    }

    @NotNull
    @Override
    public Bitbucket getBitbucket() {
        return bitbucket;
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
    public Optional<URI> getRestUri() {
        return restUri;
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

        private Bitbucket bitbucket;
        private Optional<String> name;
        private Optional<String> remoteName;
        private Optional<URI> restUri;
        private URI uri;
        private VcsType vcsType;

        protected Builder(@NotNull VirtualFile rootDirectory) {
            this.rootDirectory = requireNonNull(rootDirectory, "rootDirectory");
            this.name = empty();
            this.remoteName = empty();
            this.restUri = empty();
        }

        @NotNull
        public B bitbucket(@NotNull Bitbucket bitbucket) {
            this.bitbucket = requireNonNull(bitbucket, "bitbucket");
            return self();
        }

        @NotNull
        public B name(@NotNull String name) {
            this.name = of(requireNonNull(name, "name"));
            return self();
        }

        @NotNull
        public B remoteName(@NotNull String remoteName) {
            this.remoteName = of(requireNonNull(remoteName, "remoteName"));
            return self();
        }

        @NotNull
        public B restUri(@NotNull URI restUri) {
            this.restUri = of(requireNonNull(restUri, "restUri"));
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
