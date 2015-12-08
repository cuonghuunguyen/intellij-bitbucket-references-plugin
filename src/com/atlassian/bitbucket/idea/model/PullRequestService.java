package com.atlassian.bitbucket.idea.model;

import java.util.List;

public interface PullRequestService {
    List<PullRequest> getOpenPullRequests();
}
