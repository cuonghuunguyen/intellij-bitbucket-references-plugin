package com.atlassian.bitbucket.idea.server;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.URI;

public interface BitbucketServerChecker {

    @Nullable
    URI getBitbucketServerUriIfExists(@NotNull Scheme detectedScheme,
                                      @NotNull String detectedHost,
                                      int detectedPort,
                                      @NotNull String detectedApplicationPath);

    enum Scheme {
        HTTP("http"),
        HTTPS("https"),
        SSH("ssh");

        private final String presentation;

        Scheme(String presentation) {
            this.presentation = presentation;
        }

        public static Scheme forName(String presentation) {
            for (Scheme type : values()) {
                if (type.presentation.equals(presentation)) {
                    return type;
                }
            }
            throw new IllegalArgumentException("Unknown Bitbucket Server connection scheme " + presentation);
        }

        @Override
        public String toString() {
            return presentation;
        }
    }
}
