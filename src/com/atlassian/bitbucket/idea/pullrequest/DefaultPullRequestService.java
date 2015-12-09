package com.atlassian.bitbucket.idea.pullrequest;

import com.atlassian.bitbucket.idea.pullrequest.change.ChangedFile;
import com.atlassian.bitbucket.idea.pullrequest.change.ChangedFilesProvider;
import com.atlassian.bitbucket.idea.pullrequest.change.DefaultChangedFile;
import com.atlassian.bitbucket.idea.pullrequest.comment.DummyCommentsProvider;
import com.google.common.collect.ImmutableList;
import com.intellij.openapi.components.ServiceManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.text.StringUtil;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;

public class DefaultPullRequestService implements PullRequestService {

    private final Project project;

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

        DummyCommentsProvider dummyCommentsProvider = new DummyCommentsProvider();

        final DefaultChangedFile changedFile = DefaultChangedFile.builder()
                .commentProvider(dummyCommentsProvider)
                .relativePath("META-INF/plugin.xml")
                .build();

        ChangedFilesProvider changedFilesProvider = new ChangedFilesProvider() {
            @Override
            public Collection<ChangedFile> getChanges() {
                return ImmutableList.<ChangedFile>of(changedFile);
            }
        };

        return DefaultPullRequest.build(2, changedFilesProvider);
    }
}
