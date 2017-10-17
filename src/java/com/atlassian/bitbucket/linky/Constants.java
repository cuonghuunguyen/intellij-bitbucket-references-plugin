package com.atlassian.bitbucket.linky;

import java.net.URI;

public class Constants {

    public static final URI LINKY_ISSUES_URL = URI.create("https://bitbucket.org/atlassianlabs/intellij-bitbucket-references-plugin/issues?status=new&status=open");

    /**
     * Key that should be used to create {@link org.slf4j.Logger} instance.
     * It is easier to filter {@code idea.log} by just one expression
     * while troubleshooting.
     */
    public static final String LOGGER_NAME = "BitbucketReferences";

    private Constants() {
    }
}
