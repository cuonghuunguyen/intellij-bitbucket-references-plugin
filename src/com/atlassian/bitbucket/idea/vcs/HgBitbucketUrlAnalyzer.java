package com.atlassian.bitbucket.idea.vcs;

import com.atlassian.bitbucket.idea.BitbucketRemoteInfo;
import org.jetbrains.annotations.Nullable;

import java.net.URI;

public class HgBitbucketUrlAnalyzer extends AbstractBitbucketUrlAnalyzer {
    @Nullable
    public BitbucketRemoteInfo getRemoteInfo(String remoteUrl) {
        log.debug("Analyzing hg remote url '{}'", remoteUrl);
        try {
            URI remoteUri;
            try {
                remoteUri = URI.create(remoteUrl);
            } catch (IllegalArgumentException e) {
                log.warn("Failed to create URI from provided hg remote url '{}'", remoteUrl, e);
                return null;
            }

            String host = remoteUri.getHost();
            String path = remoteUri.getPath();

            log.debug("Found parameters: host '{}', path '{}'", host, path);

            if (BITBUCKET_CLOUD_HOST.equalsIgnoreCase(host)) {
                return createBitbucketCloudUriBuilder(path);
            }
        } catch (Exception e) {
            log.warn("Error while processing hg remote url '{}'", remoteUrl, e);
        }
        return null;
    }
}
