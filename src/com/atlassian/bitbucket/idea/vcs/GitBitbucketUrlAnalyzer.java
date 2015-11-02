package com.atlassian.bitbucket.idea.vcs;

import com.atlassian.bitbucket.idea.BitbucketRemoteInfo;
import com.atlassian.bitbucket.idea.cloud.BitbucketCloudRemoteInfo;
import com.atlassian.bitbucket.idea.server.BitbucketServerChecker;
import com.atlassian.bitbucket.idea.server.BitbucketServerRemoteInfo;
import org.apache.commons.lang.StringUtils;
import org.jetbrains.annotations.Nullable;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class GitBitbucketUrlAnalyzer {
    private static final String BITBUCKET_CLOUD_HOST = "bitbucket.org";
    private static final Pattern BITBUCKET_SERVER_PATH_PATTERN = Pattern.compile("(.+?)(?:/scm)?/([^/]*)/([^/]*)");
    private static final String GIT_REPO_EXTENSION = ".git";

    private final BitbucketServerChecker bitbucketServerChecker;

    public GitBitbucketUrlAnalyzer(BitbucketServerChecker bitbucketServerChecker) {
        this.bitbucketServerChecker = bitbucketServerChecker;
    }

    @Nullable
    public BitbucketRemoteInfo getRemoteInfo(String remoteUrl) {
        try {
            // TODO another workaround?
            if (remoteUrl.startsWith("git@")) {
                remoteUrl = "ssh://" + remoteUrl;
            }

            URI remoteUri;
            try {
                remoteUri = URI.create(remoteUrl);
            } catch (IllegalArgumentException e) {
                return null;
            }

            String host = remoteUri.getHost();
            String path = remoteUri.getPath();

            if (!path.endsWith(GIT_REPO_EXTENSION)) { // all git urls have .git suffix
                return null;
            }
            path = path.substring(0, path.length() - GIT_REPO_EXTENSION.length());

            // host is null for Bitbucket Cloud SSH URLs
            if (host == null) {
                String authority = remoteUri.getAuthority();
                if (authority != null && authority.toLowerCase().contains(BITBUCKET_CLOUD_HOST)) {
                    String hierarchy = authority.substring(authority.lastIndexOf(":") + 1);
                    return createBitbucketCloudUriBuilder("/" + hierarchy + path);
                }
            } else {
                if (BITBUCKET_CLOUD_HOST.equalsIgnoreCase(host)) {
                    return createBitbucketCloudUriBuilder(path);
                }

                Matcher matcher = BITBUCKET_SERVER_PATH_PATTERN.matcher(path);
                if (matcher.matches()) {
                    // TODO refactor
                    String fullHost = host;
                    int port = remoteUri.getPort();
                    if (port > 0) {
                        fullHost += ":" + port;
                    }
                    String appPath = matcher.group(1);
                    if (StringUtils.isNotBlank(appPath)) {
                        fullHost += appPath;
                    }

                    URI serverBaseUri = bitbucketServerChecker.getBitbucketServerUriIfExists(fullHost);
                    if (serverBaseUri != null) {
                        return createBitbucketServerUriBuilder(serverBaseUri, matcher.group(2), matcher.group(3));
                    }
                }
            }
        } catch (URISyntaxException ignored) {
            // TODO log exception here
        }
        return null;
    }

    private BitbucketRemoteInfo createBitbucketCloudUriBuilder(String repoPath) throws URISyntaxException {
        return new BitbucketCloudRemoteInfo(new URI("https", BITBUCKET_CLOUD_HOST, repoPath + "/", null));
    }

    private BitbucketRemoteInfo createBitbucketServerUriBuilder(URI serverBaseUri, String projectKey, String repoSlug) throws URISyntaxException {
        String path = String.format("/projects/%s/repos/%s/", projectKey, repoSlug);
        // TODO fix this
        URI baseUri = URI.create(serverBaseUri.toString() + path);
        return new BitbucketServerRemoteInfo(baseUri);
    }


}
