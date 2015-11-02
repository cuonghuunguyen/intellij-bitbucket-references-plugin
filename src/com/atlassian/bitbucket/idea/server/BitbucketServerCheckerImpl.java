package com.atlassian.bitbucket.idea.server;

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
                HttpURLConnection connection = (HttpURLConnection) uri.toURL().openConnection();
                connection.setRequestMethod("GET");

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
                            return new URI(uri.getScheme(), null, uri.getHost(), uri.getPort(), detectedApplicationPath, null, null);
                        }
                    } finally {
                        reader.close();
                    }
                }
            } catch (IOException ignored) {
                // TODO log
            }
        }

        return NON_BITBUCKET_URI;
    }

    private String getStorageKey(@NotNull String detectedHost, int detectedPort, @NotNull String detectedApplicationPath) {
        return detectedHost + (detectedPort > 0 ? ":" + detectedPort : "") + detectedApplicationPath;
    }
}
