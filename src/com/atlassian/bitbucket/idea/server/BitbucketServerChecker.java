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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BitbucketServerChecker {
    private static final String BITBUCKET_SERVER_TEST_PATH = "/rest/api/latest/application-properties";
    private static final String BITBUCKET_SERVER_RESPONSE_PATTERN = "^\\{(?=.*\\bversion\\b)(?=.*\\bbuildNumber\\b)(?=.*\\bbuildDate\\b)(?=.*\\bdisplayName\\b).*\\}$";

    private static final Map<String, URI> CHECKED_URIS = new HashMap<String, URI>();

    @Nullable
    public static URI getBitbucketServerUriIfExists(@NotNull String host) {
        // normalizing
        host = host.toLowerCase();

        URI checkedUri = CHECKED_URIS.get(host);
        if (checkedUri == null) {
            checkedUri = discoverHostUri(host);
            CHECKED_URIS.put(host, checkedUri);
        }
        return checkedUri;
    }

    private static URI discoverHostUri(String host) {
        List<URI> toBeTested = new ArrayList<URI>(2);
        try {
            toBeTested.add(new URI("http", host, BITBUCKET_SERVER_TEST_PATH, null));
            toBeTested.add(new URI("https", host, BITBUCKET_SERVER_TEST_PATH, null));
        } catch (URISyntaxException e) {
            throw new RuntimeException("Failed to create possible Bitbucket Server URIs", e);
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
                            return uri;
                        }
                    } finally {
                        reader.close();
                    }
                }
            } catch (IOException ignored) {
            }

        }

        return null;
    }
}
