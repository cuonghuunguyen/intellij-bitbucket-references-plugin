package com.atlassian.bitbucket.idea.server;

import com.atlassian.bitbucket.idea.BitbucketUriBuilder;
import com.atlassian.bitbucket.idea.LinesSelection;
import com.intellij.openapi.util.text.StringUtil;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.net.URI;
import java.util.Collections;
import java.util.List;

public class BitbucketServerUriBuilder implements BitbucketUriBuilder {
    private static final String SOURCE_VIEW_RELATIVE_PATH = "browse";

    private final URI baseRepositoryUri;
    private final VirtualFile rootDirectory;

    public BitbucketServerUriBuilder(URI baseRepositoryUri, VirtualFile rootDirectory) {
        this.baseRepositoryUri = baseRepositoryUri;
        this.rootDirectory = rootDirectory;
    }

    @Nullable
    @Override
    public URI commitView(String commitRef) {
        return baseRepositoryUri.resolve("commits/" + commitRef);
    }

    @NotNull
    @Override
    public URI sourceView() {
        return baseRepositoryUri.resolve(SOURCE_VIEW_RELATIVE_PATH);
    }

    @NotNull
    @Override
    public URI sourceViewOfFile(@NotNull VirtualFile file, @NotNull String vcsRef) {
        return sourceViewOfFileWithSelectedLines(file, Collections.<LinesSelection>emptyList(), vcsRef);
    }

    @NotNull
    @Override
    public URI sourceViewOfFileWithSelectedLines(
            @NotNull VirtualFile file,
            @NotNull List<LinesSelection> linesSelections,
            @NotNull String vcsRef) {
        String linesUriSuffix = "";
        if (!linesSelections.isEmpty()) {
            String delimiter = "";
            StringBuilder linesBuilder = new StringBuilder("#");
            for (LinesSelection selection : linesSelections) { // TODO fix excessive line number mentions e.g. 1,2,2,2-4
                linesBuilder.append(delimiter);
                delimiter = ",";

                linesBuilder.append(selection.getFirstLineNumber());
                if (selection.getFirstLineNumber() < selection.getLastLineNumber()) {
                    linesBuilder.append("-").append(selection.getLastLineNumber());
                }
            }
            linesUriSuffix = linesBuilder.toString();
        }

        return baseRepositoryUri.resolve(
                String.format("%s/%s?at=%s%s", SOURCE_VIEW_RELATIVE_PATH, getRelativeFilePath(file), vcsRef, linesUriSuffix)
        );
    }

    private String getRelativeFilePath(VirtualFile file) {
        String filePath = file.getPath();
        String rootPath = rootDirectory.getPath();

        String safeFilePath = new File(filePath).toURI().toString();
        String safeRootPath = new File(rootPath).toURI().toString();

        return StringUtil.trimStart(safeFilePath, safeRootPath);
    }

    @Override
    public String toString() {
        return "BitbucketServerUriBuilder{" +
                "baseRepositoryUri=" + baseRepositoryUri +
                ", rootDirectory=" + rootDirectory +
                '}';
    }
}
