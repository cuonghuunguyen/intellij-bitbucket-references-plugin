package com.atlassian.bitbucket.idea.server;

import com.atlassian.bitbucket.idea.BitbucketRemoteInfo;
import com.atlassian.bitbucket.idea.BitbucketUriBuilder;
import com.intellij.openapi.vfs.VirtualFile;

import java.net.URI;

public class BitbucketServerRemoteInfo implements BitbucketRemoteInfo {
    private final URI baseUri;
    private final URI baseRestUri;

    public BitbucketServerRemoteInfo(URI baseUri, URI baseRestUri) {
        this.baseUri = baseUri;
        this.baseRestUri = baseRestUri;
    }

    @Override
    public URI getBaseBitbucketUri() {
        return baseUri;
    }

    @Override
    public BitbucketUriBuilder createBitbucketUriBuilder(VirtualFile localVcsRoot) {
        return new BitbucketServerUriBuilder(baseUri, baseRestUri, localVcsRoot);
    }

    @Override
    public String toString() {
        return "BitbucketServerRemoteInfo{" +
                "baseUri=" + baseUri +
                '}';
    }
}
