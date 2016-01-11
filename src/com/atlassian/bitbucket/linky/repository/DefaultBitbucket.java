package com.atlassian.bitbucket.linky.repository;

import org.jetbrains.annotations.NotNull;

import java.net.URI;

import static java.util.Objects.requireNonNull;

public class DefaultBitbucket implements Bitbucket {
    private final URI baseRestUri;
    private final URI baseUri;
    private final Type type;

    private DefaultBitbucket(Builder builder) {
        baseRestUri = requireNonNull(builder.baseRestUri, "builder.baseRestUri");
        baseUri = requireNonNull(builder.baseUri, "builder.baseUri");
        type = requireNonNull(builder.type, "builder.type");
    }

    public static Builder cloud() {
        return new Builder(Type.CLOUD);
    }

    public static Builder server() {
        return new Builder(Type.SERVER);
    }

    @NotNull
    @Override
    public URI getBaseRestUri() {
        return baseRestUri;
    }

    @NotNull
    @Override
    public URI getBaseUri() {
        return baseUri;
    }

    @NotNull
    @Override
    public Type getType() {
        return type;
    }


    public static final class Builder {
        private final Type type;
        private URI baseUri;
        private URI baseRestUri;

        private Builder(Type type) {
            this.type = type;
        }

        @NotNull
        public Builder baseUri(@NotNull URI baseUri) {
            this.baseUri = requireNonNull(baseUri, "baseUri");
            return this;
        }

        @NotNull
        public Builder baseRestUri(@NotNull URI baseRestUri) {
            this.baseRestUri = requireNonNull(baseRestUri, "baseRestUri");
            return this;
        }

        @NotNull
        public DefaultBitbucket build() {
            return new DefaultBitbucket(this);
        }
    }
}
