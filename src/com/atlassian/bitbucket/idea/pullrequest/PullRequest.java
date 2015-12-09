package com.atlassian.bitbucket.idea.pullrequest;

import com.atlassian.bitbucket.idea.pullrequest.change.ChangedFilesProvider;

public interface PullRequest extends ChangedFilesProvider {

    int getId();

}
