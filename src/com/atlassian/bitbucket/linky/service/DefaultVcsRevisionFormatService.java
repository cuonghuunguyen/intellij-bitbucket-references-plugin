package com.atlassian.bitbucket.linky.service;

import com.intellij.openapi.vcs.AbstractVcs;
import com.intellij.openapi.vcs.history.VcsRevisionNumber;
import org.jetbrains.annotations.NotNull;
import org.zmlx.hg4idea.HgRevisionNumber;

public class DefaultVcsRevisionFormatService implements VcsRevisionFormatService {

    private final VcsAvailabilityService vcsAvailabilityService;

    public DefaultVcsRevisionFormatService(VcsAvailabilityService vcsAvailabilityService) {
        this.vcsAvailabilityService = vcsAvailabilityService;
    }

    @Override
    public String getStringRepresentation(@NotNull VcsRevisionNumber vcsRevisionNumber) {
        if (vcsAvailabilityService.isHgAvailable()) {
            if (vcsRevisionNumber instanceof HgRevisionNumber) {
                return ((HgRevisionNumber) vcsRevisionNumber).getChangeset();
            }
        }
        return vcsRevisionNumber.asString();
    }
}
