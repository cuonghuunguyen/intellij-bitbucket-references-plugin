package com.atlassian.bitbucket.linky.action.reference;

import com.atlassian.bitbucket.idea.Constants;
import com.atlassian.bitbucket.idea.components.VcsContextProvider;
import com.atlassian.bitbucket.linky.BitbucketLinky;
import com.atlassian.bitbucket.linky.service.BitbucketRepositoryService;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.actionSystem.DataContext;
import com.intellij.openapi.components.ServiceManager;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.project.DumbAwareAction;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.MessageType;
import com.intellij.openapi.ui.popup.Balloon;
import com.intellij.openapi.ui.popup.JBPopupFactory;
import com.intellij.openapi.vcs.AbstractVcs;
import com.intellij.openapi.vcs.FileStatus;
import com.intellij.openapi.vcs.FileStatusManager;
import com.intellij.openapi.vcs.ProjectLevelVcsManager;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.openapi.wm.WindowManager;
import com.intellij.ui.awt.RelativePoint;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.function.Supplier;

import static java.lang.String.format;
import static java.util.Optional.ofNullable;

public abstract class AbstractBitbucketReferenceAction extends DumbAwareAction {

    private static final Logger log = Logger.getInstance(Constants.LOGGER_NAME);

    private final String name;

    public AbstractBitbucketReferenceAction() {
        this.name = getClass().getSimpleName();
    }

    @Override
    public final void actionPerformed(AnActionEvent e) {
        DataContext dataContext = e.getDataContext();

        Boolean performed = ofNullable(e.getProject())
                .map(project -> ofNullable(CommonDataKeys.VIRTUAL_FILE.getData(dataContext))
                        .map(file -> ofNullable(ProjectLevelVcsManager.getInstance(project).getVcsFor(file))
                                .map(vcs -> ofNullable(project.getComponent(VcsContextProvider.class))
                                        .map(vcsContextProvider -> getLinky(project, file)
                                                .map(linky -> {
                                                    actionPerformed(e, file, linky, vcs, vcsContextProvider);
                                                    return true;
                                                }).orElseGet(loggingSupplier("Linky not available"))
                                        ).orElseGet(loggingSupplier("No VCS context defined"))
                                ).orElseGet(loggingSupplier("VCS not detected for selected file"))
                        ).orElseGet(loggingSupplier("Virtual file not defined"))
                ).orElseGet(loggingSupplier("Project not defined"));

        if (!performed) {
            showPopupMessage(e.getProject(), MessageType.WARNING,
                    format("Action '%s' could not be performed. Please check IDE logs.", e.getPresentation().getText()));
        }
    }

    @Override
    public final void update(AnActionEvent event) {
        Project project = event.getProject();
        VirtualFile file = CommonDataKeys.VIRTUAL_FILE.getData(event.getDataContext());

        if (project != null &&
                file != null &&
                isFileWithProperStatus(project, file)) {
            Optional<BitbucketLinky> maybeLinky = getLinky(project, file);

            boolean enabled = maybeLinky
                    .map(linky -> couldActionBeEnabled())
                    .orElse(false);

            log.debug(format("%s %s action for file '%s'", enabled ? "Enabled" : "Disabled", name, file));
            event.getPresentation().setEnabledAndVisible(enabled);
        } else {
            event.getPresentation().setEnabledAndVisible(false);
        }
    }

    protected abstract void actionPerformed(@NotNull AnActionEvent event,
                                            @NotNull VirtualFile file,
                                            @NotNull BitbucketLinky linky,
                                            @NotNull AbstractVcs vcs,
                                            @NotNull VcsContextProvider vcsContextProvider);

    protected boolean couldActionBeEnabled() { // TODO parameter list
        return true;
    }

    protected void showPopupMessage(@Nullable Project project, @NotNull MessageType messageType, @NotNull String message) {
        ofNullable(WindowManager.getInstance().getStatusBar(project))
                .ifPresent(statusBar ->
                        JBPopupFactory.getInstance()
                                .createHtmlTextBalloonBuilder(message, messageType, null)
                                .setFadeoutTime(7500)
                                .createBalloon()
                                .show(RelativePoint.getCenterOf(statusBar.getComponent()),
                                        Balloon.Position.atRight));
    }

    private Optional<BitbucketLinky> getLinky(@NotNull Project project, @NotNull VirtualFile file) {
        return ofNullable(ServiceManager.getService(project, BitbucketRepositoryService.class))
                .flatMap(service -> service.getBitbucketLinky(file));
    }

    private boolean isFileWithProperStatus(@NotNull Project project, @NotNull VirtualFile file) {
        FileStatusManager fileStatusManager = FileStatusManager.getInstance(project);
        FileStatus status = fileStatusManager.getStatus(file);
        return status != FileStatus.UNKNOWN && status != FileStatus.IGNORED;
    }

    @NotNull
    private Supplier<Boolean> loggingSupplier(String message) {
        return () -> {
            log.warn(message);
            return false;
        };
    }

}
