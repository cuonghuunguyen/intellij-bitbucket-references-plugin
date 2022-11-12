package com.atlassian.bitbucket.linky.configuration;

import com.intellij.dvcs.repo.Repository;
import com.intellij.openapi.project.ProjectUtil;
import com.intellij.openapi.vfs.VfsUtil;
import com.intellij.openapi.vfs.VirtualFile;
import org.apache.commons.lang.StringUtils;

public class UiUtil {
    private UiUtil() {
        throw new UnsupportedOperationException(getClass().getSimpleName() + " only contains static utility methods " +
                "and should not be instantiated.");
    }

    public static String repositoryRelativePath(Repository repository) {
        VirtualFile baseDir = ProjectUtil.guessProjectDir(repository.getProject());
        String relativePath = baseDir != null ? VfsUtil.getRelativePath(repository.getRoot(), baseDir) : "";
        if (StringUtils.isBlank(relativePath)) {
            relativePath = "<Project Root>";
        }
        return relativePath;
    }
}
