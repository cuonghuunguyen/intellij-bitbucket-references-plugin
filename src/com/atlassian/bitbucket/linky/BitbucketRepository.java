package com.atlassian.bitbucket.linky;

import org.jetbrains.annotations.NotNull;

import java.net.URI;

public interface BitbucketRepository extends BitbucketLinky {

    enum VcsType {GIT, MERCURIAL}

    @NotNull
    Bitbucket getBitbucket();

    @NotNull
    String getName();

    @NotNull
    String getRemoteName();

    @NotNull
    URI getRestUri();

    @NotNull
    URI getUri();

    @NotNull
    VcsType getVcsType();
}
