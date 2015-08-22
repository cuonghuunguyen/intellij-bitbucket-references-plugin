package com.atlassian.bitbucket.idea.vcs;

import com.atlassian.bitbucket.idea.BitbucketRemoteInfo;
import com.atlassian.bitbucket.idea.cloud.BitbucketCloudRemoteInfo;
import org.jetbrains.annotations.Nullable;

import java.net.URI;
import java.net.URISyntaxException;

public class HgBitbucketUrlAnalyzer {
    private static final String BITBUCKET_CLOUD_HOST = "bitbucket.org";

    @Nullable
    public BitbucketRemoteInfo getRemoteInfo(String remoteUrl) {
        try {
            URI remoteUri;
            try {
                remoteUri = URI.create(remoteUrl);
            } catch (IllegalArgumentException e) {
                return null;
            }

            String host = remoteUri.getHost();
            String path = remoteUri.getPath();

            if (BITBUCKET_CLOUD_HOST.equalsIgnoreCase(host)) {
                return new BitbucketCloudRemoteInfo(new URI("https", BITBUCKET_CLOUD_HOST, path + "/", null));
            }
        } catch (URISyntaxException ignored) {
            // TODO log exception here
        }
        return null;
    }
}
