package com.atlassian.bitbucket.linky.repository;

import com.atlassian.bitbucket.linky.BitbucketLinky;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

import java.net.URI;
import java.util.Optional;

public interface BitbucketRepository extends BitbucketLinky {

    enum VcsType {GIT, MERCURIAL}

    @NotNull
    Bitbucket getBitbucket();

    @NotNull
    VcsType getVcsType();

    @NotNull
    VirtualFile getRootDirectory();

    @NotNull
    Optional<String> getName();

    @NotNull
    Optional<String> getRemoteName();

    @NotNull
    Optional<URI> getRestUri();

    @NotNull
    URI getUri();
}
