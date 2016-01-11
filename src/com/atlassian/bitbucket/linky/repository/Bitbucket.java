package com.atlassian.bitbucket.linky.repository;

import org.jetbrains.annotations.NotNull;

import java.net.URI;
import java.util.Optional;

public interface Bitbucket {

    enum Type {CLOUD, SERVER}

    @NotNull
    URI getBaseUri();

    @NotNull
    Optional<URI> getBaseRestUri();

    @NotNull
    Type getType();
}
