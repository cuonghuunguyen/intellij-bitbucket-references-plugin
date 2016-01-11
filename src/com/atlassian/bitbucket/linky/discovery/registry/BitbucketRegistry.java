package com.atlassian.bitbucket.linky.discovery.registry;

import com.atlassian.bitbucket.linky.repository.Bitbucket;
import com.atlassian.bitbucket.linky.util.Scheme;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public interface BitbucketRegistry {

    @NotNull
    Optional<Bitbucket> createBitbucket(@NotNull Bitbucket.Type type,
                                        @NotNull Optional<Scheme> scheme,
                                        @NotNull String host,
                                        @NotNull Optional<Integer> port,
                                        @NotNull Optional<String> path);
}
