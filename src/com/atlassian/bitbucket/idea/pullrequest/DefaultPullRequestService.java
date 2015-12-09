package com.atlassian.bitbucket.idea.pullrequest;

import com.atlassian.bitbucket.idea.pullrequest.change.ChangedFile;
import com.atlassian.bitbucket.idea.pullrequest.change.ChangedFilesProvider;
import com.atlassian.bitbucket.idea.pullrequest.change.DefaultChangedFilesProvider;
import com.atlassian.bitbucket.idea.pullrequest.comment.CommentsProvider;
import com.atlassian.bitbucket.idea.pullrequest.comment.DefaultCommentsProvider;
import com.atlassian.bitbucket.idea.pullrequest.rest.PullRequestRestApi;
import com.intellij.dvcs.repo.Repository;
import com.intellij.openapi.components.ServiceManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.text.StringUtil;
import com.intellij.openapi.vfs.VirtualFile;
import org.apache.commons.lang.time.DateUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Calendar;
import java.util.Date;
import java.util.List;

public class DefaultPullRequestService implements PullRequestService {

    private final Project project;
    private final PullRequestRestApi restApi;

    private PullRequest activePullRequest;

    private DefaultPullRequestService(Project project) {
        this.project = project;
        restApi = ServiceManager.getService(project, PullRequestRestApi.class);
    }

    @Nullable
    @Override
    public PullRequest getActivePullRequest() {
        return activePullRequest;
    }

    public void setActivePullRequest(@Nullable PullRequest pullRequest) {
        activePullRequest = pullRequest;
    }


    @Override
    public ChangedFilesProvider getChangedFileProvider() {
        return new DefaultChangedFilesProvider(restApi, activePullRequest.getId());
    }

    @Override
    public CommentsProvider getCommentsProvider(ChangedFile changedFile) {
        return new DefaultCommentsProvider(restApi, activePullRequest.getId(), changedFile.getRelativePath());
    }

    @NotNull
    @Override
    public List<PullRequest> getOpenPullRequests(@NotNull Repository repository) {
        DefaultPullRequestProvider pullRequestProvider = new DefaultPullRequestProvider(restApi);
        return pullRequestProvider.getOpenPullRequests();
    }

    @NotNull
    @Override
    public String resolveRelativePath(@NotNull VirtualFile virtualFile) {
        String relativePath = StringUtil.trimStart(virtualFile.getPath(), project.getBaseDir().getPath());
        return StringUtil.trimLeading(relativePath, '/');
    }


    // TODO dummy below


    @NotNull
    private static User user(@NotNull String displayName) {
        return DefaultUser.builder()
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
