package com.atlassian.bitbucket.linky.service;

import com.atlassian.bitbucket.linky.BitbucketLinky;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public interface BitbucketLinkyService {

    /**
     * Returns {@link BitbucketLinky Bitbucket Linky} for given {@link VirtualFile file}
     */
    Optional<BitbucketLinky> getBitbucketLinky(@NotNull VirtualFile file);
}
