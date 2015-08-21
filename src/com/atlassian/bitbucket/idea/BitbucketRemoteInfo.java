package com.atlassian.bitbucket.idea;

import com.intellij.openapi.vfs.VirtualFile;

import java.net.URI;

public interface BitbucketRemoteInfo {

    URI getBaseBitbucketUri();

    BitbucketUriBuilder createBitbucketUriBuilder(VirtualFile localVcsRoot);

}
