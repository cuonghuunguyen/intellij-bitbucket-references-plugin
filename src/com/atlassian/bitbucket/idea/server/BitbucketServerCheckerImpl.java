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
    public URI getBitbucketServerUriIfExists(@NotNull String host) {
        // normalizing
        host = host.toLowerCase();

        URI checkedUri = uriStorage.getCheckedBitbucketServerUriMap().get(host);
        if (checkedUri == null) {
            try {
                checkedUri = discoverHostUri(host);
                // TODO refactor: add recheck attempts, etc.
                if (checkedUri != NON_BITBUCKET_URI) {
                    uriStorage.setCheckedUri(host, checkedUri);
                }
            } catch (URISyntaxException e) {
                e.printStackTrace();
            }
        }
        return checkedUri == NON_BITBUCKET_URI ? null : checkedUri;
    }

    @NotNull
    private URI discoverHostUri(String host) throws URISyntaxException {
        List<URI> toBeTested = new ArrayList<URI>(2);
        toBeTested.add(URI.create(String.format("http://%s%s", host, BITBUCKET_SERVER_TEST_PATH)));
        toBeTested.add(URI.create(String.format("https://%s%s", host, BITBUCKET_SERVER_TEST_PATH)));
        // TODO refactor: not host info rather host + port + path is passed to this method
//        toBeTested.add(new URI("http", host, BITBUCKET_SERVER_TEST_PATH, null));
//        toBeTested.add(new URI("https", host, BITBUCKET_SERVER_TEST_PATH, null));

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
                            return URI.create(uri.getScheme() + "://" + host);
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
}
