package com.atlassian.bitbucket.idea.server;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.URI;

public interface BitbucketServerChecker {
    @Nullable
    URI getBitbucketServerUriIfExists(@NotNull String host);
}
