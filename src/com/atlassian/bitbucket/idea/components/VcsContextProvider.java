package com.atlassian.bitbucket.idea.components;

import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

public interface VcsContextProvider {
    @NotNull
    String getCurrentVcsBranchName(VirtualFile file);
}
