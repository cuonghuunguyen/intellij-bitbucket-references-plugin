package com.atlassian.bitbucket.idea.rest;

import com.atlassian.bitbucket.idea.BitbucketUriBuilder;
import com.atlassian.bitbucket.idea.components.BitbucketUriBuilderProvider;
import com.google.gson.JsonObject;
import com.intellij.openapi.project.Project;

import java.io.IOException;

public class DefaultRestClientService implements RestClient {

    private final Project project;

    private DefaultRestClientService(Project project) {
        this.project = project;
    }

    @Override
    public JsonObject get(String path) throws IOException {
        BitbucketUriBuilderProvider uriBuilderProvider = project.getComponent(BitbucketUriBuilderProvider.class);
        BitbucketUriBuilder bitbucketUriBuilder = uriBuilderProvider.getBitbucketUriBuilder(project.getBaseDir());

        if (bitbucketUriBuilder != null) {
            return new DefaultRestClient(bitbucketUriBuilder.repositoryRestUri()).get(path);
        } else {
            throw new IllegalStateException("No remote Bitbucket");
        }
    }
}
