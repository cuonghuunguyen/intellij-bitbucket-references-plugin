package com.atlassian.bitbucket.linky.util;

import org.apache.http.client.utils.URIBuilder;
import org.jetbrains.annotations.NotNull;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Optional;
import java.util.function.Consumer;

import static java.util.Optional.empty;
import static java.util.Optional.of;

public class Uris {

    private Uris() {
        throw new UnsupportedOperationException(getClass().getSimpleName() + " only contains static utility methods " +
                "and should not be instantiated.");
    }

    @NotNull
    public static Optional<URI> parseRemote(@NotNull String remote, @NotNull Consumer<URISyntaxException> onError) {
        try {
            return of(new URIBuilder(remote).build());
        } catch (URISyntaxException e) {
            onError.accept(e);
            return empty();
        }
    }

    @NotNull
    public static Optional<URI> buildUri(@NotNull UriScheme scheme,
                                         @NotNull String host,
                                         @NotNull Optional<Integer> port,
                                         @NotNull Optional<String> path,
                                         @NotNull Consumer<URISyntaxException> onError) {
        try {
            return of(new URIBuilder()
                    .setScheme(scheme.toString())
                    .setHost(host)
                    .setPort(port.orElse(-1))
                    .setPath(path.orElse(""))
                    .build());
        } catch (URISyntaxException e) {
            onError.accept(e);
            return empty();
        }
    }

}
