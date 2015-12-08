package com.atlassian.bitbucket.idea.toolwindow;

import com.intellij.openapi.project.Project;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ToolWindowFactory;
import com.intellij.ui.content.Content;
import com.intellij.ui.content.ContentFactory;
import com.intellij.ui.content.ContentManager;
import org.jetbrains.annotations.NotNull;

public class PullRequestToolWindowFactory implements ToolWindowFactory {
    @Override
    public void createToolWindowContent(@NotNull Project project, @NotNull ToolWindow toolWindow) {
        final ContentManager contentManager = toolWindow.getContentManager();
        final PullRequestPanel pullRequestPanel = new PullRequestPanel(project);
        final Content content = ContentFactory.SERVICE.getInstance().
                createContent(pullRequestPanel, "Pull Requests", false);
        content.setCloseable(false);
        contentManager.addContent(content);
    }
}
