package com.atlassian.bitbucket.linky.discovery.registry;

import com.atlassian.bitbucket.idea.Constants;
import com.atlassian.bitbucket.linky.repository.Bitbucket;
import com.atlassian.bitbucket.linky.repository.DefaultBitbucket;
import com.atlassian.bitbucket.linky.util.Scheme;
import com.intellij.openapi.diagnostic.Logger;
import org.apache.http.client.utils.URIBuilder;
import org.jetbrains.annotations.NotNull;

import java.net.URISyntaxException;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static java.util.Optional.*;

public class DefaultBitbucketRegistry implements BitbucketRegistry {

    private static final Logger log = Logger.getInstance(Constants.LOGGER_NAME);

    private final Map<BitbucketKey, Bitbucket> bitbuckets = new HashMap<>();

    @NotNull
    @Override
    public Optional<Bitbucket> createBitbucket(@NotNull Bitbucket.Type type,
                                               @NotNull Optional<Scheme> scheme,
                                               @NotNull String host,
                                               @NotNull Optional<Integer> port,
                                               @NotNull Optional<String> path) {
        BitbucketKey bitbucketKey = new BitbucketKey(
                type,
                scheme.map(Scheme::toString).orElse(""),
                host,
                port.orElse(-1),
                path.orElse(""));

        Optional<Bitbucket> bitbucket = ofNullable(bitbuckets.get(bitbucketKey));
        if (!bitbucket.isPresent()) {
            bitbucket = createBitbucketCloud(host);
            bitbucket.ifPresent(bb -> bitbuckets.put(bitbucketKey, bb));
        }

        return bitbucket;
    }

    private Optional<Bitbucket> createBitbucketCloud(String host) {
        try {
            return of(DefaultBitbucket.cloud()
                    .baseUri(new URIBuilder().setScheme("https").setHost(host).build())
//                    .baseRestUri() TODO yet no REST for Bitbucket cloud
                    .build());
        } catch (URISyntaxException e) {
            log.warn("Failed to create Bitbucket Cloud reference for host '%s'", e);
            return empty();
        }
    }

    private static class BitbucketKey {
        private final Bitbucket.Type type;
        private final String scheme;
        private final String host;
        private final int port;
        private final String path;

        private BitbucketKey(Bitbucket.Type type, String scheme, String host, int port, String path) {
            this.type = type;
            this.scheme = scheme;
            this.host = host;
            this.port = port;
            this.path = path;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            BitbucketKey that = (BitbucketKey) o;
            return port == that.port &&
                    type == that.type &&
                    Objects.equals(scheme, that.scheme) &&
                    Objects.equals(host, that.host) &&
                    Objects.equals(path, that.path);
        }

        @Override
        public int hashCode() {
            return Objects.hash(type, scheme, host, port, path);
        }
    }
}
