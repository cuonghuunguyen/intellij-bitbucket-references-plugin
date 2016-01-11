package com.atlassian.bitbucket.linky.repository;

import org.jetbrains.annotations.NotNull;

import java.net.URI;

public interface Bitbucket {

    enum Type {CLOUD, SERVER}

    @NotNull
    URI getBaseUri();

    @NotNull
    URI getBaseRestUri();

    @NotNull
    Type getType();
}
