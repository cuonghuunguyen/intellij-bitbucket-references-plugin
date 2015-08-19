package com.atlassian.bitbucket.idea;

public class PropertiesProviderAccess implements PropertiesProvider {
    private final static PropertiesProvider delegate = new ConstantPropertiesProvider(); // TODO to be replaced

    private static PropertiesProvider ourInstance = new PropertiesProviderAccess();

    private PropertiesProviderAccess() {
    }

    public static PropertiesProvider getInstance() {
        return ourInstance;
    }

    @Override
    public String getBitbucketRepositoryBaseURL() {
        return delegate.getBitbucketRepositoryBaseURL();
    }

    @Override
    public RemoteAppType getRemoteAppType() {
        return delegate.getRemoteAppType();
    }

    @Override
    public VcsType getVcsType() {
        return delegate.getVcsType();
    }

    private static class ConstantPropertiesProvider implements PropertiesProvider {
        @Override
        public String getBitbucketRepositoryBaseURL() {
            return "https://stash.dev.internal.atlassian.com/projects/STASH/repos/stash/browse";
        }

        @Override
        public RemoteAppType getRemoteAppType() {
            return RemoteAppType.SERVER;
        }

        @Override
        public VcsType getVcsType() {
            return VcsType.GIT;
        }
    }

}
