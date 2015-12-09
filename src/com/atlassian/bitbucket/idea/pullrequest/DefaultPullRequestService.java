package com.atlassian.bitbucket.idea.pullrequest;

import com.atlassian.bitbucket.idea.pullrequest.change.ChangedFile;
import com.atlassian.bitbucket.idea.pullrequest.change.ChangedFilesProvider;
import com.atlassian.bitbucket.idea.pullrequest.change.DefaultChangedFile;
import com.atlassian.bitbucket.idea.pullrequest.comment.DummyCommentsProvider;
import com.google.common.collect.ImmutableList;
import com.intellij.dvcs.repo.Repository;
import com.intellij.openapi.components.ServiceManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.text.StringUtil;
import com.intellij.openapi.vfs.VirtualFile;
import org.apache.commons.lang.time.DateUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Calendar;
import java.util.Collection;
import java.util.Date;
import java.util.List;

public class DefaultPullRequestService implements PullRequestService {

    private static final DummyCommentsProvider DUMMY_COMMENTS_PROVIDER = new DummyCommentsProvider();
    private static final ChangedFile CHANGED_FILE = DefaultChangedFile.builder()
            .commentProvider(DUMMY_COMMENTS_PROVIDER)
            .relativePath("META-INF/plugin.xml")
            .build();
    private static final ChangedFilesProvider CHANGED_FILES_PROVIDER = new ChangedFilesProvider() {
        @Override
        public Collection<ChangedFile> getChanges() {
            return ImmutableList.of(CHANGED_FILE);
        }
    };
    private static final PullRequest PULL_REQUEST = DefaultPullRequest.build(1,
            user("Brent Plump"),
            CHANGED_FILES_PROVIDER,
            utcMidnightDate(2015, 12, 8),
            "Add the SuperApp!");

    private final Project project;
    private PullRequest activePullRequest;

    private DefaultPullRequestService(Project project) {
        this.project = project;
    }

    public static PullRequestService getInstance(@NotNull Project project) {
        return ServiceManager.getService(project, PullRequestService.class);
    }

    @NotNull
    @Override
    public String resolveRelativePath(@NotNull VirtualFile virtualFile) {
        String relativePath = StringUtil.trimStart(virtualFile.getPath(), project.getBaseDir().getPath());
        return StringUtil.trimLeading(relativePath, '/');
    }

    @Nullable
    @Override
    public PullRequest getActivePullRequest() {
        return activePullRequest;
    }

    public void setActivePullRequest(@Nullable PullRequest pullRequest) {
        activePullRequest = pullRequest;
    }

    @NotNull
    @Override
    public List<PullRequest> getOpenPullRequests(@NotNull Repository repository) {
        return ImmutableList.<PullRequest>builder()
                .add(PULL_REQUEST)
                .add(DefaultPullRequest.build(7605, user("Monkey Monkey"), CHANGED_FILES_PROVIDER, utcMidnightDate(2015, 10, 31), "Do something hard"))
                .add(DefaultPullRequest.build(123, user("Fire Team"), CHANGED_FILES_PROVIDER, utcMidnightDate(2015, 12, 4), "Add indexing"))
                .build();
    }

    @NotNull
    private static BitbucketUser user(@NotNull String displayName) {
        return DefaultBitbucketUser.builder()
                .displayName(displayName)
                .build();
    }

    @NotNull
    private static Date utcMidnightDate(int year, int month, int dayOfMonth) {
        Calendar cal = Calendar.getInstance(DateUtils.UTC_TIME_ZONE);
        //noinspection MagicConstant
        cal.set(year, month - 1, dayOfMonth, 0, 0, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }
}
