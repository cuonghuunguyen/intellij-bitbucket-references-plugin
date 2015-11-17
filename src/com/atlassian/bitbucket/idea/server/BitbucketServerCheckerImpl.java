package com.atlassian.bitbucket.idea.server;

import com.atlassian.bitbucket.idea.Constants;
import com.intellij.openapi.diagnostic.Logger;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;

public class BitbucketServerCheckerImpl implements BitbucketServerChecker {
    private static final String BITBUCKET_SERVER_TEST_PATH = "/rest/api/latest/application-properties";
    private static final String BITBUCKET_SERVER_RESPONSE_PATTERN = "^\\{(?=.*\\bversion\\b)(?=.*\\bbuildNumber\\b)(?=.*\\bbuildDate\\b)(?=.*\\bdisplayName\\b).*\\}$";
    private static final URI NON_BITBUCKET_URI = URI.create("file://unknown");

    private static final Logger log = Logger.getInstance(Constants.LOGGER_NAME);

    private final BitbucketServerCheckedBaseUriStorage uriStorage = new BitbucketServerCheckedBaseUriStorage();

    @Nullable
    @Override
    public URI getBitbucketServerUriIfExists(@NotNull Scheme detectedScheme,
                                             @NotNull String detectedHost,
                                             int detectedPort,
                                             @NotNull String detectedApplicationPath) {
        detectedHost = detectedHost.toLowerCase();
        detectedApplicationPath = detectedApplicationPath.toLowerCase();

        String storageKey = getStorageKey(detectedHost, detectedPort, detectedApplicationPath);

        URI checkedUri = uriStorage.getCheckedBitbucketServerUriMap().get(storageKey);
        if (checkedUri == null) {
            try {
                checkedUri = discoverHostUri(detectedScheme, detectedHost, detectedPort, detectedApplicationPath);
                // TODO refactor: add recheck attempts, etc.
                if (checkedUri != NON_BITBUCKET_URI) {
                    uriStorage.setCheckedUri(storageKey, checkedUri);
                }
            } catch (URISyntaxException e) {
                e.printStackTrace();
            }
        }
        return checkedUri == NON_BITBUCKET_URI ? null : checkedUri;
    }

    @NotNull
    private URI discoverHostUri(@NotNull Scheme detectedScheme,
                                @NotNull String detectedHost,
                                int detectedPort,
                                @NotNull String detectedApplicationPath) throws URISyntaxException {
        String fullTestPath = detectedApplicationPath + BITBUCKET_SERVER_TEST_PATH;
        List<URI> toBeTested = new ArrayList<URI>(4);
        if (detectedScheme == Scheme.SSH) {
            toBeTested.add(new URI("https", null, detectedHost, -1, fullTestPath, null, null));
            toBeTested.add(new URI("http", null, detectedHost, -1, fullTestPath, null, null));
            toBeTested.add(new URI("https", null, detectedHost, detectedPort, fullTestPath, null, null));
            toBeTested.add(new URI("http", null, detectedHost, detectedPort, fullTestPath, null, null));
        } else {
            toBeTested.add(new URI(detectedScheme.toString(), null, detectedHost, detectedPort, fullTestPath, null, null));
            toBeTested.add(new URI(detectedScheme.toString(), null, detectedHost, -1, fullTestPath, null, null));
        }

        for (URI uri : toBeTested) {
            try {
                log.debug(String.format("Checking URI '%s' for Bitbucket Server presence on host '%s'", uri.toString(), detectedHost));
                HttpURLConnection connection = (HttpURLConnection) uri.toURL().openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(4000);
                connection.setReadTimeout(4000);

                if (connection.getResponseCode() < 400) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                    try {
                        StringBuilder sb = new StringBuilder();

                        String line;
                        while ((line = reader.readLine()) != null) {
                            sb.append(line);
                        }

                        String response = sb.toString();
                        if (response.matches(BITBUCKET_SERVER_RESPONSE_PATTERN)) {
                            URI bitbucketServerUri = new URI(uri.getScheme(), null, uri.getHost(), uri.getPort(), detectedApplicationPath, null, null);
                            log.info(String.format("Resolved Bitbucket Server URI '%s'", bitbucketServerUri));
                            return bitbucketServerUri;
                        }
                    } finally {
                        reader.close();
                    }
                }
            } catch (IOException e) {
                log.debug(String.format("Error occurred while checking URI '%s'", uri), e);
            }
        }

        log.debug(String.format("Bitbucket Server not found on host '%s', possible port '%s' and application path '%s'",
                detectedHost, detectedPort, detectedApplicationPath));
        return NON_BITBUCKET_URI;
    }

    private String getStorageKey(@NotNull String detectedHost, int detectedPort, @NotNull String detectedApplicationPath) {
        return detectedHost + (detectedPort > 0 ? ":" + detectedPort : "") + detectedApplicationPath;
    }
}
