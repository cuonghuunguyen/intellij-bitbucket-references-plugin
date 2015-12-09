package com.atlassian.bitbucket.idea.model;

import com.intellij.openapi.vfs.VirtualFile;

import java.util.List;

public interface PullRequestService {
    List<PullRequest> getOpenPullRequests(VirtualFile root);
}
