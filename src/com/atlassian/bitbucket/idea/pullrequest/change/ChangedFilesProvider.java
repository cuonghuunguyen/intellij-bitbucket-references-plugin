package com.atlassian.bitbucket.idea.pullrequest.change;

import java.util.Collection;

public interface ChangedFilesProvider {

    Collection<ChangedFile> getChanges();
}
