package com.atlassian.bitbucket.linky.discovery.hg;

import com.atlassian.bitbucket.idea.Constants;
import com.atlassian.bitbucket.linky.discovery.VcsRemoteAnalyzer;
import com.atlassian.bitbucket.linky.discovery.registry.BitbucketRegistry;
import com.atlassian.bitbucket.linky.repository.BitbucketRepository;
import com.atlassian.bitbucket.linky.repository.CloudBitbucketRepository;
import com.atlassian.bitbucket.linky.util.Scheme;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.vfs.VirtualFile;
import org.apache.http.client.utils.URIBuilder;
import org.jetbrains.annotations.NotNull;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Optional;

import static com.atlassian.bitbucket.idea.Constants.BITBUCKET_CLOUD_HOST;
import static com.atlassian.bitbucket.linky.repository.Bitbucket.Type.CLOUD;
import static com.atlassian.bitbucket.linky.repository.BitbucketRepository.VcsType.MERCURIAL;
import static com.atlassian.bitbucket.linky.util.Scheme.HTTPS;
import static java.lang.String.format;
import static java.util.Optional.*;

public class HgRemoteAnalyzer implements VcsRemoteAnalyzer {

    private static final Logger log = Logger.getInstance(Constants.LOGGER_NAME);

    private final BitbucketRegistry bitbucketRegistry;

    public HgRemoteAnalyzer(BitbucketRegistry bitbucketRegistry) {
        this.bitbucketRegistry = bitbucketRegistry;
    }

    @NotNull
    @Override
    public Optional<BitbucketRepository> bitbucketRepositoryFor(@NotNull VirtualFile root, @NotNull String remote) {
        log.debug(format("Analyzing hg remote url '%s'", remote));

        return parseRemote(remote)
                .filter(uri -> ofNullable(uri.getHost())
                        .map(u -> u.contains(BITBUCKET_CLOUD_HOST))
                        .orElse(false))
                .flatMap(uri -> bitbucketRepositoryFor(root, uri));
    }

    private Optional<URI> parseRemote(String remote) {
        try {
            Optional<URI> uri = of(URI.create(remote));
            uri.ifPresent(u ->
                    log.debug(format("Found parameters: host '%s', path '%s'", u.getHost(), u.getPath())));
            return uri;
        } catch (IllegalArgumentException e) {
            log.warn(format("Failed to create URI from provided hg remote url '%s'", remote), e);
            return empty();
        }
    }

    private Optional<BitbucketRepository> bitbucketRepositoryFor(VirtualFile root, URI remoteUri) {
        String host = remoteUri.getHost();

        return bitbucketRegistry.createBitbucket(CLOUD, empty(), host, empty(), empty())
                .flatMap(bb -> buildUri(HTTPS, host, remoteUri.getPath())
                        .map(uri -> CloudBitbucketRepository.builder(root)
                                .bitbucket(bb)
                                .vcsType(MERCURIAL)
//                                .name() TODO yet no name for the repository
//                                .remoteName() TODO yet yno remote name for the repository
//                                .restUri() TODO yet no REST for Bitbucket Cloud
                                .uri(uri)
                                .build()));
    }

    private Optional<URI> buildUri(Scheme scheme, String host, String path) {
        try {
            return of(new URIBuilder().setScheme(scheme.toString()).setHost(host).setPath(path).build());
        } catch (URISyntaxException e) {
            log.warn(format("Failed to create URI with scheme '%s', host '%s' and path '%s", scheme, host, path), e);
            return empty();
        }
    }
}
