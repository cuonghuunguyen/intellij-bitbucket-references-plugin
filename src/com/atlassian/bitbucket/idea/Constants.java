package com.atlassian.bitbucket.idea;

public class Constants {

    /**
     * Key that should be used to create {@link org.slf4j.Logger} instance.
     * It is easier to filter {@code idea.log} by just one expression
     * while troubleshooting.
     */
    public static final String LOGGER_NAME = "BitbucketReferences";

    private Constants() {
    }
}
