package com.atlassian.bitbucket.idea.server;

import com.atlassian.bitbucket.idea.BitbucketRemoteInfo;
import com.atlassian.bitbucket.idea.BitbucketUriBuilder;
import com.intellij.openapi.vfs.VirtualFile;

import java.net.URI;

public class BitbucketServerRemoteInfo implements BitbucketRemoteInfo {
    private final URI baseUri;

    public BitbucketServerRemoteInfo(URI baseUri) {
        this.baseUri = baseUri;
    }

    @Override
    public URI getBaseBitbucketUri() {
        return baseUri;
    }

    @Override
    public BitbucketUriBuilder createBitbucketUriBuilder(VirtualFile localVcsRoot) {
        return new BitbucketServerUriBuilder(baseUri, localVcsRoot);
    }

    @Override
    public String toString() {
        return "BitbucketServerRemoteInfo{" +
                "baseUri=" + baseUri +
                '}';
    }
}
