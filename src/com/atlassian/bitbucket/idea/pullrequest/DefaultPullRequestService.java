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
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.List;

public class DefaultPullRequestService implements PullRequestService {

    private static final DummyCommentsProvider DUMMY_COMMENTS_PROVIDER = new DummyCommentsProvider();
    private static final ChangedFile CHANGED_FILE = DefaultChangedFile.builder()
            .commentProvider(DUMMY_COMMENTS_PROVIDER)
            .relativePath("META-INF/plugin.xml")
            .build();
    private static final ChangedFilesProvider CHANGED_FILES_PROVIDER = () -> ImmutableList.of(CHANGED_FILE);
    private static final PullRequest PULL_REQUEST = DefaultPullRequest.build(1,
            "Brent Plump",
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
    public String resolveRelativePath(VirtualFile virtualFile) {
        String relativePath = StringUtil.trimStart(virtualFile.getPath(), project.getBaseDir().getPath());
        return StringUtil.trimLeading(relativePath, '/');
    }

    @Nullable
    @Override
    public PullRequest getActivePullRequest() {
        return PULL_REQUEST;
    }

    @NotNull
    @Override
    public List<PullRequest> getOpenPullRequests(Repository repository) {
        return ImmutableList.<PullRequest>builder()
                .add(PULL_REQUEST)
                .add(DefaultPullRequest.build(7605, "Monkey Monkey", CHANGED_FILES_PROVIDER, utcMidnightDate(2015, 10, 31), "Do something hard"))
                .add(DefaultPullRequest.build(123, "Fire Team", CHANGED_FILES_PROVIDER, utcMidnightDate(2015, 12, 4), "Add indexing"))
                .build();
    }

    @NotNull
    private static Date utcMidnightDate(int year, int month, int dayOfMonth) {
        return Date.from(LocalDate.of(year, month, dayOfMonth).atStartOfDay().toInstant(ZoneOffset.UTC));
    }
}
