package com.atlassian.bitbucket.idea.components;

import com.atlassian.bitbucket.idea.actions.OpenCommitInBitbucketAction;
import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.vcs.annotate.AnnotationGutterActionProvider;
import com.intellij.openapi.vcs.annotate.FileAnnotation;
import org.jetbrains.annotations.NotNull;

public class AnnotationGutterRevealCommitInBitbucketActionProvider implements AnnotationGutterActionProvider {
    @NotNull
    @Override
    public AnAction createAction(@NotNull FileAnnotation annotation) {
        return new OpenCommitInBitbucketAction(annotation);
    }

}