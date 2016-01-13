package com.atlassian.bitbucket.linky.service;

import com.intellij.openapi.vcs.AbstractVcs;
import com.intellij.openapi.vcs.history.VcsRevisionNumber;
import org.jetbrains.annotations.NotNull;

public interface VcsRevisionFormatService {

    String getStringRepresentation(@NotNull VcsRevisionNumber vcsRevisionNumber);
}
