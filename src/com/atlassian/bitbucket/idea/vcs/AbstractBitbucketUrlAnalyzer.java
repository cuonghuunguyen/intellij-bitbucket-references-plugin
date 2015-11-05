package com.atlassian.bitbucket.idea.vcs;

import com.atlassian.bitbucket.idea.BitbucketRemoteInfo;
import com.atlassian.bitbucket.idea.Constants;
import com.atlassian.bitbucket.idea.cloud.BitbucketCloudRemoteInfo;
import com.atlassian.bitbucket.idea.server.BitbucketServerRemoteInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.URISyntaxException;

/*package-local*/ abstract class AbstractBitbucketUrlAnalyzer {
    protected static final String BITBUCKET_CLOUD_HOST = "bitbucket.org";

    protected static final Logger log = LoggerFactory.getLogger(Constants.LOGGER_NAME);

    protected BitbucketRemoteInfo createBitbucketCloudUriBuilder(String repoPath) throws URISyntaxException {
        URI baseUri = new URI("https", BITBUCKET_CLOUD_HOST, repoPath + "/", null);
        log.debug("Preparing Bitbucket Cloud URI Builder with base URI '{}'", baseUri);
        return new BitbucketCloudRemoteInfo(baseUri);
    }

    protected BitbucketRemoteInfo createBitbucketServerUriBuilder(URI serverBaseUri, String projectKey, String repoSlug) {
        String path = String.format("/projects/%s/repos/%s/", projectKey, repoSlug);
        // TODO refactor this
        URI baseUri = URI.create(serverBaseUri.toString() + path);
        log.debug("Preparing Bitbucket Server URI Builder with base URI '{}'", baseUri);
        return new BitbucketServerRemoteInfo(baseUri);
    }
}
