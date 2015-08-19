package com.atlassian.bitbucket.idea.vcs;

import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

public interface VcsInformationProvider {

    @NotNull
    VcsInfo getVcsInformationForFile(VirtualFile file);
}
