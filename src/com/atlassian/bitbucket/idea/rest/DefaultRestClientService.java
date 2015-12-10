package com.atlassian.bitbucket.idea.rest;

import com.atlassian.bitbucket.idea.BitbucketUriBuilder;
import com.atlassian.bitbucket.idea.components.BitbucketUriBuilderProvider;
import com.google.gson.JsonObject;
import com.intellij.openapi.project.Project;

import java.io.IOException;

public class DefaultRestClientService implements RestClient {

    private final Project project;

    private RestClient delegate;

    private DefaultRestClientService(Project project) {
        this.project = project;
    }

    @Override
    public JsonObject get(String path) throws IOException {
        return getRestClient().get(path);
    }

    @Override
    public void post(String path, String jsonBody) throws IOException {
        getRestClient().post(path, jsonBody);
    }

    private RestClient getRestClient() {
        if (delegate == null) {
            BitbucketUriBuilderProvider uriBuilderProvider = project.getComponent(BitbucketUriBuilderProvider.class);
            BitbucketUriBuilder bitbucketUriBuilder = uriBuilderProvider.getBitbucketUriBuilder(project.getBaseDir());

            if (bitbucketUriBuilder != null) {
                delegate = new DefaultRestClient(bitbucketUriBuilder.repositoryRestUri());
            } else {
                throw new IllegalStateException("No remote Bitbucket");
            }
        }
        return delegate;
    }
}
