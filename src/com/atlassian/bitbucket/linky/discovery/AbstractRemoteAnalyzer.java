package com.atlassian.bitbucket.linky.discovery;

import com.atlassian.bitbucket.linky.service.hosting.HostingRegistry;
import com.atlassian.bitbucket.linky.util.Uris;
import com.intellij.dvcs.repo.Repository;
import com.intellij.openapi.components.ServiceManager;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.project.Project;
import org.jetbrains.annotations.NotNull;

import java.net.URI;
import java.util.Optional;

import static com.atlassian.bitbucket.linky.Constants.LOGGER_NAME;
import static java.lang.String.format;
import static java.util.Optional.ofNullable;

public abstract class AbstractRemoteAnalyzer implements VcsRemoteAnalyzer {

    protected static final Logger log = Logger.getInstance(LOGGER_NAME);

    protected final HostingRegistry hostingRegistry;
    protected final Project project;

    protected AbstractRemoteAnalyzer(Project project) {
        this.project = project;

        this.hostingRegistry = ServiceManager.getService(project, HostingRegistry.class);
    }

    protected String getCurrentVcsReference(@NotNull Repository repository) {
        return ofNullable(repository.getCurrentBranchName())
                .orElseGet(() -> ofNullable(repository.getCurrentRevision())
                        .orElse(""));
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
