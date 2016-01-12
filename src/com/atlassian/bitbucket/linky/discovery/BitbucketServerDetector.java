package com.atlassian.bitbucket.linky.discovery;

import com.atlassian.bitbucket.idea.Constants;
import com.atlassian.bitbucket.linky.hosting.Hosting;
import com.atlassian.bitbucket.linky.hosting.HostingRegistry;
import com.atlassian.bitbucket.linky.util.UriScheme;
import com.google.common.collect.ImmutableList;
import com.intellij.openapi.diagnostic.Logger;
import org.jetbrains.annotations.NotNull;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Optional;

import static java.lang.String.format;
import static java.util.Collections.emptyList;

public class BitbucketServerDetector {

    private static final Logger log = Logger.getInstance(Constants.LOGGER_NAME);

    private static final String BITBUCKET_SERVER_TEST_PATH = "/rest/api/latest/application-properties";
    private static final String BITBUCKET_SERVER_RESPONSE_PATTERN =
            "^\\{(?=.*\\bversion\\b)(?=.*\\bbuildNumber\\b)(?=.*\\bbuildDate\\b)(?=.*\\bdisplayName\\b).*\\}$";

    private final HostingRegistry hostingRegistry;

    public BitbucketServerDetector(HostingRegistry hostingRegistry) {
        this.hostingRegistry = hostingRegistry;
    }

    @NotNull
    public Optional<Hosting> discoverBitbucketServer(@NotNull UriScheme detectedScheme,
                                                     @NotNull String detectedHost,
                                                     int detectedPort,
                                                     @NotNull String detectedApplicationPath) {
        detectedHost = detectedHost.toLowerCase();
        detectedApplicationPath = detectedApplicationPath.toLowerCase();

        return getUriListToCheck(detectedScheme, detectedHost, detectedPort, detectedApplicationPath).stream()
                .filter(this::isBitbucketServerUri)
                .findFirst()
                .flatMap(hostingRegistry::createBitbucketServer);
    }

    private List<URI> getUriListToCheck(UriScheme detectedScheme, String host, int port, String path) {
        String fullTestPath = path + BITBUCKET_SERVER_TEST_PATH;

        try {
            if (detectedScheme == UriScheme.SSH) {
                return ImmutableList.of(
                        new URI("https", null, host, -1, fullTestPath, null, null),
                        new URI("http", null, host, -1, fullTestPath, null, null),
                        new URI("https", null, host, port, fullTestPath, null, null),
                        new URI("http", null, host, port, fullTestPath, null, null));
            } else {
                return ImmutableList.of(
                        new URI(detectedScheme.toString(), null, host, port, fullTestPath, null, null),
                        new URI(detectedScheme.toString(), null, host, -1, fullTestPath, null, null));
            }
        } catch (URISyntaxException e) {
            log.warn("Failed to prepare list of URIs to check", e);
        }

        return emptyList();
    }

    // TODO extract transport
    private boolean isBitbucketServerUri(URI uri) {
        try {
            log.debug(format("Checking URI '%s' for Bitbucket Server presence", uri.toString()));
            HttpURLConnection connection = (HttpURLConnection) uri.toURL().openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(4000);
            connection.setReadTimeout(4000);

            if (connection.getResponseCode() < 400) {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()))) {
                    StringBuilder sb = new StringBuilder();

                    String line;
                    while ((line = reader.readLine()) != null) {
                        sb.append(line);
                    }

                    String response = sb.toString();
                    if (response.matches(BITBUCKET_SERVER_RESPONSE_PATTERN)) {
                        log.info(format("Found Bitbucket Server on URI '%s'", uri));
                        return true;
                    }
                }
            }
        } catch (IOException e) {
            log.debug(format("Error occurred while checking URI '%s'", uri), e);
        }
        return false;
    }

}
