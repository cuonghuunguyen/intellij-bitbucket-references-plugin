package com.atlassian.bitbucket.linky.repository;

import com.intellij.openapi.util.text.StringUtil;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

import java.net.URI;

import static java.util.Objects.requireNonNull;

public abstract class AbstractBitbucketRepository<B extends AbstractBitbucketRepository.Builder<B>>
        implements BitbucketRepository {
    protected final Bitbucket bitbucket;
    protected final VcsType vcsType;
    protected final String name;
    protected final String remoteName;
    protected final URI restUri;
    protected final URI uri;
    protected final VirtualFile rootDirectory;

    protected AbstractBitbucketRepository(Builder builder) {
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
    public String getName() {
        return name;
    }

    @NotNull
    @Override
    public String getRemoteName() {
        return remoteName;
    }

    @NotNull
    @Override
    public URI getRestUri() {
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
        private String name;
        private String remoteName;
        private URI restUri;
        private URI uri;
        private VcsType vcsType;

        protected Builder(@NotNull VirtualFile rootDirectory) {
            this.rootDirectory = requireNonNull(rootDirectory, "rootDirectory");
        }

        @NotNull
        public Builder bitbucket(@NotNull Bitbucket bitbucket) {
            this.bitbucket = requireNonNull(bitbucket, "bitbucket");
            return this;
        }

        @NotNull
        public Builder name(@NotNull String name) {
            this.name = requireNonNull(name, "name");
            return this;
        }

        @NotNull
        public Builder remoteName(@NotNull String remoteName) {
            this.remoteName = requireNonNull(remoteName, "remoteName");
            return this;
        }

        @NotNull
        public Builder restUri(@NotNull URI restUri) {
            this.restUri = requireNonNull(restUri, "restUri");
            return this;
        }

        @NotNull
        public Builder uri(@NotNull URI uri) {
            this.uri = requireNonNull(uri, "uri");
            return this;
        }

        @NotNull
        public Builder vcsType(@NotNull BitbucketRepository.VcsType vcsType) {
            this.vcsType = requireNonNull(vcsType, "vcsType");
            return this;
        }

        protected abstract B self();
    }
}
