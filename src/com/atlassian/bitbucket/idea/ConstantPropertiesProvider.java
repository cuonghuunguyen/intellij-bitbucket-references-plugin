package com.atlassian.bitbucket.idea;

public class ConstantPropertiesProvider implements PropertiesProvider {
    private final static String BASE_URL = "https://stash.dev.internal.atlassian.com/projects/STASH/repos/stash/browse";

    private static ConstantPropertiesProvider ourInstance = new ConstantPropertiesProvider();

    public static ConstantPropertiesProvider getInstance() {
        return ourInstance;
    }

    private ConstantPropertiesProvider() {
    }

    @Override
    public String getBitbucketRepositoryBaseURL() {
        return BASE_URL;
    }
}
