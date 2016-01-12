package com.atlassian.bitbucket.linky.discovery;

import com.atlassian.bitbucket.idea.Constants;
import com.atlassian.bitbucket.linky.hosting.HostingRegistry;
import com.atlassian.bitbucket.linky.util.Uris;
import com.intellij.openapi.diagnostic.Logger;
import org.jetbrains.annotations.NotNull;

import java.net.URI;
import java.util.Optional;

import static java.lang.String.format;

public abstract class AbstractRemoteAnalyzer implements VcsRemoteAnalyzer {

    protected static final Logger log = Logger.getInstance(Constants.LOGGER_NAME);

    protected final HostingRegistry hostingRegistry;

    protected AbstractRemoteAnalyzer(HostingRegistry hostingRegistry) {
        this.hostingRegistry = hostingRegistry;
    }

    @NotNull
    protected Optional<URI> parseRemote(@NotNull String remote) {
        Optional<URI> maybeUri = Uris.parseRemote(remote, e ->
                log.warn(format("Failed to create URI from provided URL '%s'", remote), e));

        maybeUri.ifPresent(uri ->
                log.debug(format("Parsed URI parameters: host '%s', path '%s'", uri.getHost(), uri.getPath())));

        return maybeUri;
    }

}
