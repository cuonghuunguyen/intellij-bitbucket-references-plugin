package com.atlassian.bitbucket.idea;

public interface PropertiesProvider {

    enum RemoteAppType {CLOUD, SERVER, UNSUPPORTED;}

    enum VcsType {GIT, HG, UNKNOWN}

    String getBitbucketRepositoryBaseURL();

    RemoteAppType getRemoteAppType();

    VcsType getVcsType();
}
