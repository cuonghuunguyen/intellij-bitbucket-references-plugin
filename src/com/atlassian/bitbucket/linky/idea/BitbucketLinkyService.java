package com.atlassian.bitbucket.linky.idea;

import com.atlassian.bitbucket.linky.BitbucketLinky;
import com.atlassian.bitbucket.linky.repository.BitbucketRepository;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public interface BitbucketLinkyService {

    /**
     * Returns {@link BitbucketLinky Bitbucket Linky} for given {@link VirtualFile file}
     */
    Optional<BitbucketLinky> getBitbucketLinky(@NotNull VirtualFile file);
}
