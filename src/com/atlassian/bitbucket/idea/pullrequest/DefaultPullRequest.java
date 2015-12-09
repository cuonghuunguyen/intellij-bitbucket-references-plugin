package com.atlassian.bitbucket.idea.pullrequest;

import com.atlassian.bitbucket.idea.pullrequest.change.ChangedFile;
import com.atlassian.bitbucket.idea.pullrequest.change.ChangedFilesProvider;

import java.util.Collection;
import java.util.Date;

public class DefaultPullRequest implements PullRequest {

    private final BitbucketUser author;
    private final int id;
    private final ChangedFilesProvider changedFilesProviderDelegate;
    private final Date created;
    private final String title;

    private DefaultPullRequest(int id, BitbucketUser author, ChangedFilesProvider changedFilesProviderDelegate, Date created, String title) {
        this.id = id;
        this.author = author;
        this.changedFilesProviderDelegate = changedFilesProviderDelegate;
        this.created = created;
        this.title = title;
    }

    public static DefaultPullRequest build(int id, BitbucketUser author, ChangedFilesProvider changedFilesProviderDelegate, Date created, String title) {
        return new DefaultPullRequest(id, author, changedFilesProviderDelegate, created, title);
    }

    @Override
    public BitbucketUser getAuthor() {
        return author;
    }

    @Override
    public Collection<ChangedFile> getChanges() {
        return changedFilesProviderDelegate.getChanges();
    }

    @Override
    public Date getCreatedDate() {
        return created;
    }

    @Override
    public String getTitle() {
        return title;
    }

    @Override
    public int getId() {
        return id;
    }
}
