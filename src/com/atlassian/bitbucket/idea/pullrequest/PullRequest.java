package com.atlassian.bitbucket.idea.pullrequest;

import com.atlassian.bitbucket.idea.pullrequest.change.ChangedFilesProvider;

import java.util.Date;

public interface PullRequest extends ChangedFilesProvider {

    User getAuthor();

    Date getCreatedDate();

    int getId();

    String getTitle();
}
