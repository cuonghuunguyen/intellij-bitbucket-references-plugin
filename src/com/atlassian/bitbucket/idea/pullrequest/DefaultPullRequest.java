package com.atlassian.bitbucket.idea.pullrequest;

import com.atlassian.bitbucket.idea.pullrequest.change.ChangedFile;
import com.atlassian.bitbucket.idea.pullrequest.change.ChangedFilesProvider;

import java.util.Collection;

public class DefaultPullRequest implements PullRequest {

    private final int id;
    private final ChangedFilesProvider changedFilesProviderDelegate;

    private DefaultPullRequest(int id, ChangedFilesProvider changedFilesProviderDelegate) {
        this.id = id;
        this.changedFilesProviderDelegate = changedFilesProviderDelegate;
    }

    public static DefaultPullRequest build(int id, ChangedFilesProvider changedFilesProviderDelegate) {
        return new DefaultPullRequest(id, changedFilesProviderDelegate);
    }

    @Override
    public int getId() {
        return id;
    }

    @Override
    public Collection<ChangedFile> getChanges() {
        return changedFilesProviderDelegate.getChanges();
    }
}
