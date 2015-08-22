package com.atlassian.bitbucket.idea.components;

import com.atlassian.bitbucket.idea.actions.CopyBitbucketFileReferenceAction;
import com.atlassian.bitbucket.idea.actions.RevealFileInBitbucketAction;
import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.openapi.actionSystem.Anchor;
import com.intellij.openapi.actionSystem.Constraints;
import com.intellij.openapi.actionSystem.DefaultActionGroup;
import com.intellij.openapi.components.ApplicationComponent;
import org.jetbrains.annotations.NotNull;

public class ActionsRegistratorComponent implements ApplicationComponent {
    @Override
    public void initComponent() {
        ActionManager actionManager = ActionManager.getInstance();
        registerCopyFileReferenceAction(actionManager);
        registerRevealFileAction(actionManager);
    }

    private void registerCopyFileReferenceAction(ActionManager actionManager) {
        CopyBitbucketFileReferenceAction copyFileReferenceAction = new CopyBitbucketFileReferenceAction();
        actionManager.registerAction("Bitbucket.CopyFileReference", copyFileReferenceAction);

        Constraints afterCopyReference = new Constraints(Anchor.AFTER, "CopyReference");
        ((DefaultActionGroup) actionManager.getAction("CutCopyPasteGroup")).add(copyFileReferenceAction, afterCopyReference);
        ((DefaultActionGroup) actionManager.getAction("EditorTabPopupMenu")).add(copyFileReferenceAction, afterCopyReference);
        ((DefaultActionGroup) actionManager.getAction("EditorPopupMenu")).add(copyFileReferenceAction, afterCopyReference);
    }

    private void registerRevealFileAction(ActionManager actionManager) {
        RevealFileInBitbucketAction revealFileAction = new RevealFileInBitbucketAction();
        actionManager.registerAction("Bitbucket.RevealFileInBrowser", revealFileAction);

        Constraints afterRevealIn = new Constraints(Anchor.AFTER, "RevealIn");
        ((DefaultActionGroup) actionManager.getAction("ProjectViewPopupMenu")).add(revealFileAction, afterRevealIn);
    }

    @Override
    public void disposeComponent() {
    }

    @NotNull
    @Override
    public String getComponentName() {
        return "BitbucketReferencesPlugin";
    }
}
