package com.atlassian.bitbucket.linky.service.hosting;

import com.atlassian.bitbucket.linky.hosting.Hosting;
import org.jetbrains.annotations.NotNull;

import java.net.URI;
import java.util.Optional;

public interface HostingRegistry {

    @NotNull
    Optional<Hosting> createBitbucketCloud(@NotNull String host);

    @NotNull
    Optional<Hosting> createBitbucketServer(@NotNull URI applicationUri);

    @NotNull
    Optional<Hosting> getHosting(@NotNull String host,
                                 @NotNull Optional<Integer> port,
                                 @NotNull Optional<String> path);
}
