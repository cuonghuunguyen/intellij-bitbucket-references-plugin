package com.atlassian.bitbucket.idea.vcs;

import com.atlassian.bitbucket.idea.BitbucketRemoteInfo;
import com.atlassian.bitbucket.idea.server.BitbucketServerChecker;
import com.atlassian.bitbucket.idea.server.BitbucketServerChecker.Scheme;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.URI;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class GitBitbucketUrlAnalyzer extends AbstractBitbucketUrlAnalyzer {
    private static final Pattern BITBUCKET_SERVER_PATH_PATTERN = Pattern.compile("(.*?)(?:/scm)?/([^/]*)/([^/]*)");
    private static final String GIT_REPO_EXTENSION = ".git";
    private static final String[] SUPPORTED_URI_SCHEMES_PATTERN = {"ssh", "http", "https"};

    private final BitbucketServerChecker bitbucketServerChecker;

    public GitBitbucketUrlAnalyzer(BitbucketServerChecker bitbucketServerChecker) {
        this.bitbucketServerChecker = bitbucketServerChecker;
    }

    @Nullable
    public BitbucketRemoteInfo getRemoteInfo(@NotNull String remoteUrl) {
        remoteUrl = remoteUrl.toLowerCase();
        log.debug(String.format("Analyzing git remote url '%s'", remoteUrl));
        try {
            // TODO another workaround?
            if (!remoteUrl.contains("://")) {
                log.debug(String.format("Prepending remote url '%s' with ssh scheme for further analysis", remoteUrl));
                remoteUrl = "ssh://" + remoteUrl;
            }

            URI remoteUri;
            try {
                remoteUri = URI.create(remoteUrl);
            } catch (IllegalArgumentException e) {
                log.warn(String.format("Failed to create URI from provided git remote url '%s'", remoteUrl), e);
                return null;
            }

            String scheme = remoteUri.getScheme();
            String host = remoteUri.getHost();
            int port = remoteUri.getPort();
            String authority = remoteUri.getAuthority();
            String path = remoteUri.getPath();

            log.debug(String.format("Found parameters: scheme '%s', host '%s', port '%d', authority '%s', path '%s'", scheme, host, port, authority, path));

            if (path.endsWith(GIT_REPO_EXTENSION)) {
                path = path.substring(0, path.length() - GIT_REPO_EXTENSION.length());
            }

            // host might be null for Bitbucket Cloud SSH URLs
            if (host == null) {
                if (authority != null && authority.contains(BITBUCKET_CLOUD_HOST)) {
                    int colonIndex = authority.lastIndexOf(":");

                    host = authority.substring(authority.indexOf("@") + 1, colonIndex);
                    String hierarchy = authority.substring(colonIndex + 1);
                    return createBitbucketCloudUriBuilder(host, "/" + hierarchy + path);
                }
            } else {
                if (host.contains(BITBUCKET_CLOUD_HOST)) {
                    return createBitbucketCloudUriBuilder(path);
                }

                Matcher matcher = BITBUCKET_SERVER_PATH_PATTERN.matcher(path);
                if (matcher.matches()) {
                    URI serverBaseUri = bitbucketServerChecker.getBitbucketServerUriIfExists(Scheme.forName(scheme), host, port, matcher.group(1));
                    if (serverBaseUri != null) {
                        return createBitbucketServerUriBuilder(serverBaseUri, matcher.group(2), matcher.group(3));
                    }
                    log.info(String.format("Path '%s' of git remote url '%s' matches Bitbucket Server repository path pattern but no base URI resolved",
                            path, remoteUrl));
                }
            }
        } catch (Exception e) { // TODO refactor me
            log.warn(String.format("Error while processing git remote url '%s'", remoteUrl), e);
        }
        return null;
    }
}
