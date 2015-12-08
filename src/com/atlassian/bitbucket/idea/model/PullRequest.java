package com.atlassian.bitbucket.idea.model;

import java.util.Date;

public class PullRequest {
    private final String projectKey;
    private final String repoSlug;
    private final int id;
    private final String description;
    private final String author;
    private final Date created;

    public PullRequest(String projectKey, String repoSlug, int id, String description, String author, Date created) {
        this.projectKey = projectKey;
        this.repoSlug = repoSlug;
        this.id = id;
        this.description = description;
        this.author = author;
        this.created = created;
    }

    public String getDescription() {
        return description;
    }

    public String getAuthor() {
        return author;
    }

    public Date getCreated() {
        return created;
    }

    public String getProjectKey() {
        return projectKey;
    }

    public String getRepoSlug() {
        return repoSlug;
    }

    public int getId() {
        return id;
    }
}
