package com.atlassian.bitbucket.idea.cloud;

import com.atlassian.bitbucket.idea.BitbucketRemoteInfo;
import com.atlassian.bitbucket.idea.BitbucketUriBuilder;
import com.intellij.openapi.vfs.VirtualFile;

import java.net.URI;

public class BitbucketCloudRemoteInfo implements BitbucketRemoteInfo {
    private final URI baseUri;

    public BitbucketCloudRemoteInfo(URI baseUri) {
        this.baseUri = baseUri;
    }

    @Override
    public URI getBaseBitbucketUri() {
        return baseUri;
    }

    @Override
    public BitbucketUriBuilder createBitbucketUriBuilder(VirtualFile localVcsRoot) {
        return new BitbucketCloudUriBuilder(baseUri, localVcsRoot);
    }

    @Override
    public String toString() {
        return "BitbucketCloudRemoteInfo{" +
                "baseUri=" + baseUri +
                '}';
    }
}
