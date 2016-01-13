package com.atlassian.bitbucket.linky.action.reference;

import com.intellij.ide.BrowserUtil;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.MessageType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.URI;

public class OpenFileInBitbucketAction extends AbstractFileUrlInBitbucketAction {
    @Override
    protected void actionPerformed(@Nullable Project project, @NotNull URI fileUri) {
        BrowserUtil.browse(fileUri);
        showPopupMessage(project, MessageType.INFO, fileUri.toString() + " is now being opened in browser");
    }
}
