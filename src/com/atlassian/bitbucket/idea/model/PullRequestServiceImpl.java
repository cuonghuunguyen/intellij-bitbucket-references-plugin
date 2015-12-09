package com.atlassian.bitbucket.idea.model;

import com.google.common.collect.ImmutableList;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.List;

public class PullRequestServiceImpl implements PullRequestService {
    @Override
    public List<PullRequest> getOpenPullRequests(VirtualFile root) {
        return ImmutableList.<PullRequest>builder()
                .add(new PullRequest("~BPLUMP", "test-idea-pr-project", 1, "Add the SuperApp!", "Brent Plump", utcMidnightDate(2015, 12, 8)))
                .add(new PullRequest("STASH", "stash", 7605, "Do something hard", "Monkey Monkey", utcMidnightDate(2015, 10, 31)))
                .add(new PullRequest("BB", "bitbucket-search", 123, "Add indexing", "Fire Team", utcMidnightDate(2015, 12, 4)))
                .build();
    }

    @NotNull
    private Date utcMidnightDate(int year, int month, int dayOfMonth) {
        return Date.from(LocalDate.of(year, month, dayOfMonth).atStartOfDay().toInstant(ZoneOffset.UTC));
    }
}
