package com.atlassian.bitbucket.linky.repository;

import com.atlassian.bitbucket.linky.BitbucketLinky;
import org.jetbrains.annotations.NotNull;

import java.net.URI;

public interface BitbucketRepository extends BitbucketLinky {

    enum VcsType {GIT, MERCURIAL}

    @NotNull
    Bitbucket getBitbucket();

    @NotNull
    VcsType getVcsType();

    @NotNull
    String getName();

    @NotNull
    String getRemoteName();

    @NotNull
    URI getRestUri();

    @NotNull
    URI getUri();
}
