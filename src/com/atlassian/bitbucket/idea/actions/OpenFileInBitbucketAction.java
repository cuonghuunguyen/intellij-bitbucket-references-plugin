package com.atlassian.bitbucket.idea.actions;

import com.intellij.ide.BrowserUtil;
import com.intellij.openapi.project.Project;
import org.jetbrains.annotations.NotNull;

import java.net.URI;

public class OpenFileInBitbucketAction extends AbstractBitbucketFileReferenceAction {

    @Override
    public void performActionWithUri(@NotNull Project project, URI uri) {
        BrowserUtil.browse(uri.toASCIIString());
        setStatusBarText(project, uri.toString() + " is now being opened in browser");
    }
}
