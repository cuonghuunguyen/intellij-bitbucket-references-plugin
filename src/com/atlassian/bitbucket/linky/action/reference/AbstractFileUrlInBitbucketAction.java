package com.atlassian.bitbucket.linky.action.reference;

import com.atlassian.bitbucket.idea.LinesSelection;
import com.atlassian.bitbucket.idea.components.VcsContextProvider;
import com.atlassian.bitbucket.linky.BitbucketLinky;
import com.atlassian.bitbucket.linky.service.VcsRevisionFormatService;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.components.ServiceManager;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.editor.SelectionModel;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vcs.AbstractVcs;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.URI;
import java.util.ArrayList;

import static java.util.Optional.ofNullable;

public abstract class AbstractFileUrlInBitbucketAction extends AbstractBitbucketReferenceAction {

    @Override
    protected final void actionPerformed(@NotNull AnActionEvent event,
                                         @NotNull VirtualFile file,
                                         @NotNull BitbucketLinky linky,
                                         @NotNull AbstractVcs vcs,
                                         @NotNull VcsContextProvider vcsContextProvider) {
        URI linkUri = getUriToFileSourceView(
                linky,
                file,
                CommonDataKeys.EDITOR.getData(event.getDataContext()),
                getVcsRef(file, vcs, vcsContextProvider));

        actionPerformed(event.getProject(), linkUri);
    }

    protected abstract void actionPerformed(@Nullable Project project, @NotNull URI fileUri);

    private URI getUriToFileSourceView(BitbucketLinky linky, VirtualFile file, @Nullable Editor editor, String vcsRef) {
        if (editor == null) {
            return linky.getSourceViewUri(file, vcsRef);
        }

        SelectionModel selectionModel = editor.getSelectionModel();
        int[] starts = selectionModel.getBlockSelectionStarts();
        int[] ends = selectionModel.getBlockSelectionEnds();

        Document document = editor.getDocument();
        ArrayList<LinesSelection> linesSelections = new ArrayList<>(starts.length);
        for (int i = 0; i < starts.length; i++) {
            linesSelections.add(LinesSelection.of(
                    document.getLineNumber(starts[i]) + 1,
                    document.getLineNumber(ends[i]) + 1
            ));
        }
        return linky.getSourceViewUri(file, linesSelections, vcsRef);
    }

    private String getVcsRef(VirtualFile file, AbstractVcs vcs, VcsContextProvider vcsContextProvider) {
        return ofNullable(vcs.getDiffProvider())
                .flatMap(diffProvider -> ofNullable(diffProvider.getCurrentRevision(file))
                        .map(revision -> ServiceManager.getService(VcsRevisionFormatService.class)
                                .getStringRepresentation(revision)))
                .orElseGet(() -> vcsContextProvider.getCurrentVcsBranchName(file));
    }
}
