package com.atlassian.bitbucket.idea.vcs;

import com.atlassian.bitbucket.idea.BitbucketRemoteInfo;
import com.atlassian.bitbucket.idea.Constants;
import com.atlassian.bitbucket.idea.cloud.BitbucketCloudRemoteInfo;
import com.atlassian.bitbucket.idea.server.BitbucketServerRemoteInfo;
import com.intellij.openapi.diagnostic.Logger;

import java.net.URI;
import java.net.URISyntaxException;

/*package-local*/ abstract class AbstractBitbucketUrlAnalyzer {
    protected static final String BITBUCKET_CLOUD_HOST = "bitbucket.org";

    protected static final Logger log = Logger.getInstance(Constants.LOGGER_NAME);

    protected BitbucketRemoteInfo createBitbucketCloudUriBuilder(String repoPath) throws URISyntaxException {
        return createBitbucketCloudUriBuilder(BITBUCKET_CLOUD_HOST, repoPath);
    }

    protected BitbucketRemoteInfo createBitbucketCloudUriBuilder(String hostname, String repoPath) throws URISyntaxException {
        URI baseUri = new URI("https", hostname, repoPath + "/", null);
        log.debug(String.format("Preparing Bitbucket Cloud URI Builder with base URI '%s'", baseUri));
        return new BitbucketCloudRemoteInfo(baseUri);
    }

    protected BitbucketRemoteInfo createBitbucketServerUriBuilder(URI serverBaseUri, String projectKey, String repoSlug) {
        URI baseUri = URI.create(serverBaseUri.toString() + getPath(projectKey, repoSlug));
        log.debug(String.format("Preparing Bitbucket Server URI Builder with base URI '%s'", baseUri));
        return new BitbucketServerRemoteInfo(baseUri);
    }

    private String getPath(String projectKey, String repoSlug) {
        if (projectKey.startsWith("~")) {
            return String.format("/users/%s/repos/%s/", projectKey.substring(1), repoSlug);
        }
        return String.format("/projects/%s/repos/%s/", projectKey, repoSlug);
    }
}
