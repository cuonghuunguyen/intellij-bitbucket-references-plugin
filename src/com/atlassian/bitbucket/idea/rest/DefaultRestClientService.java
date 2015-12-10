package com.atlassian.bitbucket.idea.rest;

import com.atlassian.bitbucket.idea.BitbucketUriBuilder;
import com.atlassian.bitbucket.idea.components.BitbucketUriBuilderProvider;
import com.atlassian.bitbucket.idea.configuration.BitbucketSettingsService;
import com.google.gson.JsonObject;
import com.intellij.openapi.project.Project;

import java.io.IOException;

public class DefaultRestClientService implements RestClient {

    private final Project project;
    private final BitbucketSettingsService settingsService;

    private DefaultRestClientService(Project project, BitbucketSettingsService settingsService) {
        this.project = project;
        this.settingsService = settingsService;
    }

    @Override
    public JsonObject get(String path) throws IOException {
        BitbucketUriBuilderProvider uriBuilderProvider = project.getComponent(BitbucketUriBuilderProvider.class);
        BitbucketUriBuilder bitbucketUriBuilder = uriBuilderProvider.getBitbucketUriBuilder(project.getBaseDir());

        if (bitbucketUriBuilder != null) {
            return new DefaultRestClient(bitbucketUriBuilder.repositoryRestUri(), settingsService).get(path);
        } else {
            throw new IllegalStateException("No remote Bitbucket");
        }
    }
}
