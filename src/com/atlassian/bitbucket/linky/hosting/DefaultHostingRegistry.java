package com.atlassian.bitbucket.linky.hosting;

import com.atlassian.bitbucket.linky.util.UriScheme;
import com.intellij.openapi.diagnostic.Logger;
import org.jetbrains.annotations.NotNull;

import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static com.atlassian.bitbucket.idea.Constants.LOGGER_NAME;
import static com.atlassian.bitbucket.linky.util.UriScheme.HTTPS;
import static com.atlassian.bitbucket.linky.util.Uris.buildUri;
import static java.lang.String.format;
import static java.util.Optional.*;

public class DefaultHostingRegistry implements HostingRegistry {

    private static final Logger log = Logger.getInstance(LOGGER_NAME);

    // TODO persist
    private final Map<String, Hosting> clouds = new HashMap<>();
    private final Map<ServerKey, Hosting> servers = new HashMap<>();

    @NotNull
    @Override
    public Optional<Hosting> createBitbucketCloud(@NotNull String host) {
        Optional<Hosting> cloud = ofNullable(clouds.get(host));
        if (!cloud.isPresent()) {
            cloud = constructBitbucketCloud(host);
            cloud.ifPresent(bb -> clouds.put(host, bb));
        }

        return cloud;
    }

    @NotNull
    @Override
    public Optional<Hosting> createBitbucketServer(@NotNull URI applicationUri) {
        Optional<UriScheme> maybeScheme = UriScheme.forName(applicationUri.getScheme());

        if (!maybeScheme.isPresent()) {
            return empty();
        }

        UriScheme scheme = maybeScheme.get();
        String host = applicationUri.getHost();
        Optional<Integer> port = of(applicationUri.getPort());
        Optional<String> path = ofNullable(applicationUri.getPath());

        ServerKey serverKey = ServerKey.of(host, port, path);

        Optional<Hosting> server = ofNullable(servers.get(serverKey));
        if (!server.isPresent()) {
            server = constructBitbucketServer(scheme, host, port, path);
            server.ifPresent(bb -> servers.put(serverKey, bb));
        }

        return server;
    }

    @NotNull
    @Override
    public Optional<Hosting> getHosting(@NotNull String host,
                                        @NotNull Optional<Integer> port,
                                        @NotNull Optional<String> path) {
        return of(ofNullable(servers.get(ServerKey.of(host, port, path))))
                .orElseGet(() -> ofNullable(clouds.get(host)));
    }

    private Optional<Hosting> constructBitbucketCloud(String host) {
        return buildUri(HTTPS, host, empty(), of("/"), e -> log.warn("Failed to build URI for Bitbucket Cloud", e))
                .map(uri -> DefaultHosting.cloud()
                        .baseUri(uri)
//                        .baseRestUri() TODO yet no REST for Bitbucket cloud
                        .build())
                .map(this::ongoingLog);
    }

    private Optional<Hosting> constructBitbucketServer(UriScheme scheme,
                                                       String host,
                                                       Optional<Integer> port,
                                                       Optional<String> path) {
        return buildUri(scheme, host, port, path, e -> log.warn("Failed to build URI for Bitbucket Server", e))
                .map(uri -> DefaultHosting.server()
                        .baseUri(uri)
                        .baseRestUri(uri.resolve("/rest/api/latest/"))
                        .build())
                .map(this::ongoingLog);
    }

    private Hosting ongoingLog(Hosting hosting) {
        log.debug(format("Created hosting '%s'", hosting));
        return hosting;
    }

    private static class ServerKey {
        private final String host;
        private final int port;
        private final String path;

        public static ServerKey of(String host, Optional<Integer> port, Optional<String> path) {
            return new ServerKey(host, port.orElse(-1), path.orElse(""));
        }

        private ServerKey(String host, int port, String path) {
            this.host = host;
            this.port = port;
            this.path = path;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            ServerKey that = (ServerKey) o;
            return port == that.port &&
                    Objects.equals(host, that.host) &&
                    Objects.equals(path, that.path);
        }

        @Override
        public int hashCode() {
            return Objects.hash(host, port, path);
        }
    }
}
