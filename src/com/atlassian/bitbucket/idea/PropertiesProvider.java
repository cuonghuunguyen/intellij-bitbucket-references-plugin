package com.atlassian.bitbucket.idea;

public interface PropertiesProvider {

    String getBitbucketRepositoryBaseURL();

    RemoteAppType getRemoteAppType();

    VcsType getVcsType();

    enum RemoteAppType {CLOUD, SERVER, UNSUPPORTED;}

    enum VcsType {GIT, HG, UNKNOWN}
}
