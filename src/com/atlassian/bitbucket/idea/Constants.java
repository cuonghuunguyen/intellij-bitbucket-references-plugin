package com.atlassian.bitbucket.idea;

import com.intellij.openapi.util.IconLoader;

import javax.swing.*;

public class Constants {

    /**
     * Icon that should be used for actions related to Bitbucket
     */
    public static final Icon BITBUCKET_ICON = IconLoader.getIcon("/icons/bitbucket.png");

    /**
     * Key that should be used to create {@link org.slf4j.Logger} instance.
     * It is easier to filter {@code idea.log} by just one expression
     * while troubleshooting.
     */
    public static final String LOGGER_NAME = "BitbucketReferences";

    private Constants() {
    }
}
