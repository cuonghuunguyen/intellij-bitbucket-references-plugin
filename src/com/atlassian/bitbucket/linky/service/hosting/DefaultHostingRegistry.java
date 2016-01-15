package com.atlassian.bitbucket.linky.service.hosting;

import com.atlassian.bitbucket.linky.hosting.DefaultHosting;
import com.atlassian.bitbucket.linky.hosting.Hosting;
import com.atlassian.bitbucket.linky.util.UriScheme;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.components.State;
import com.intellij.openapi.components.Storage;
import com.intellij.openapi.components.StoragePathMacros;
import com.intellij.openapi.diagnostic.Logger;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.URI;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import static com.atlassian.bitbucket.linky.Constants.LOGGER_NAME;
import static com.atlassian.bitbucket.linky.util.UriScheme.HTTPS;
import static com.atlassian.bitbucket.linky.util.Uris.buildUri;
import static java.lang.String.format;
import static java.util.Collections.emptyMap;
import static java.util.Collections.unmodifiableMap;
import static java.util.Optional.*;

@State(name = "BitbucketHostingRegistry",
        storages = {
                @Storage(id = "file", file = StoragePathMacros.APP_CONFIG + "/bitbucket-hosting-registry.xml")
        }
)
public class DefaultHostingRegistry implements HostingRegistry, PersistentStateComponent<HostingRegistryState> {

    private static final Logger log = Logger.getInstance(LOGGER_NAME);

    private final Map<String, Hosting> clouds = new HashMap<>();
    private final Map<BitbucketServerKeyBean, Hosting> servers = new HashMap<>();

    @NotNull
    @Override
    public Optional<Hosting> getBitbucketCloud(@NotNull String host) {
        return ofNullable(clouds.get(host.toLowerCase()));
    }

    @NotNull
    @Override
    public Optional<Hosting> getBitbucketServer(@NotNull UriScheme scheme,
                                                @NotNull String host,
                                                int port,
                                                @NotNull String path) {
        return ofNullable(servers.get(BitbucketServerKeyBean.of(scheme, host, port, path)));
    }

    @NotNull
    @Override
    public Optional<Hosting> registerBitbucketCloud(@NotNull String host) {
        return getOrRegisterHosting(clouds, host, () -> createBitbucketCloud(host.toLowerCase(Locale.ROOT)));
    }

    @NotNull
    @Override
    public Optional<Hosting> registerBitbucketServer(@NotNull UriScheme scheme,
                                                     @NotNull String host,
                                                     int port,
                                                     @NotNull String path,
                                                     @NotNull URI applicationUri) {
        BitbucketServerKeyBean serverKey = BitbucketServerKeyBean.of(scheme, host, port, path);

        return getOrRegisterHosting(servers, serverKey, () -> createBitbucketServer(applicationUri));
    }

    @Nullable
    @Override
    public HostingRegistryState getState() {
        if (clouds.isEmpty() && servers.isEmpty()) {
            return null;
        }
        return HostingRegistryState.with(unmodifiableMap(clouds), unmodifiableMap(servers));
    }

    @Override
    public void loadState(HostingRegistryState state) {
        clouds.clear();
        clouds.putAll(state.getConvertedClouds());

        servers.clear();
        servers.putAll(state.getConvertedServers());
    }

    private Optional<Hosting> createBitbucketCloud(String host) {
        return buildUri(of(HTTPS), of(host), empty(), of("/"), emptyMap(), empty(),
                e -> log.warn("Failed to build URI for Bitbucket Cloud", e))
                .map(uri -> DefaultHosting.cloud()
                        .baseUri(uri)
//                        .baseRestUri() TODO yet no REST for Bitbucket cloud
                        .build());
    }

    private Optional<Hosting> createBitbucketServer(URI applicationUri) {
        return of(DefaultHosting.server()
                .baseUri(applicationUri)
                .baseRestUri(applicationUri.resolve("/rest/api/latest/"))
                .build());
    }

    private <K, H> Optional<H> getOrRegisterHosting(Map<K, H> storage, K key, Supplier<Optional<H>> hostingSupplier) {
        Optional<H> hosting = ofNullable(storage.get(key));
        if (!hosting.isPresent()) {
            hosting = hostingSupplier.get();
            hosting.ifPresent(v -> {
                storage.put(key, v);
                log.debug(format("Created hosting '%s'", v));
            });
        }
        return hosting;
    }
}
