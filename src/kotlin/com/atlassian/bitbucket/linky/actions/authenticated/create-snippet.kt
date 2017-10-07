package com.atlassian.bitbucket.linky.actions.authenticated

import com.atlassian.bitbucket.linky.Constants.LOGGER_NAME
import com.atlassian.bitbucket.linky.actions.showStatusBarPopupMessage
import com.atlassian.bitbucket.linky.hosting.BitbucketCloud
import com.atlassian.bitbucket.linky.hosting.BitbucketCloudRegistry
import com.atlassian.bitbucket.linky.rest.BitbucketRestClientProvider
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.components.ServiceManager
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.MessageType
import com.intellij.openapi.ui.popup.JBPopupFactory
import com.intellij.openapi.ui.popup.PopupStep
import com.intellij.openapi.ui.popup.util.BaseListPopupStep
import com.intellij.openapi.vfs.VirtualFile
import icons.BitbucketLinkyIcons
import rx.Completable
import rx.Single
import rx.schedulers.Schedulers
import javax.swing.Icon


private val log = Logger.getInstance(LOGGER_NAME)

class CreateSnippetAction : DumbAwareAction() {
    private val actionDescription = "create a snippet"

    override fun update(e: AnActionEvent) {
        val ctx = gatherContext(e)
        if (ctx == null) {
            e.presentation.isEnabledAndVisible = false
        } else {
            val cloudRegistry = ServiceManager.getService(ctx.project, BitbucketCloudRegistry::class.java)
            val clouds = cloudRegistry.list()
            e.presentation.isEnabledAndVisible = clouds.isNotEmpty()
        }
    }

    override fun actionPerformed(e: AnActionEvent) {
        val ctx = gatherContext(e) ?: return
        val project = ctx.project

        val cloudRegistry = ServiceManager.getService(project, BitbucketCloudRegistry::class.java)
        val clouds = cloudRegistry.list().sortedBy { it.type }

        if (clouds.size > 1) {
            JBPopupFactory.getInstance()
                    .createListPopup(CloudListPopup(clouds, { createSnippetOnSelectedCloud(project, it) }))
                    .showCenteredInCurrentWindow(project)
        } else {
            createSnippetOnSelectedCloud(project, clouds.single())
        }
    }

    private fun createSnippetOnSelectedCloud(project: Project, cloud: BitbucketCloud) {
        val restClientProvider = ServiceManager.getService(project, BitbucketRestClientProvider::class.java)
        val cloudAuthHelper = ServiceManager.getService(project, CloudAuthenticationHelper::class.java)

        val createSnippet = cloudAuthHelper.cloudAuthenticatedAction(actionDescription, cloud) {
            Single.fromCallable { restClientProvider.bitbucketCloudRestClient(cloud, true) }
                    .flatMapCompletable { it.testConnectivity().authenticated() }
                    .andThen(Completable.fromAction { showStatusBarPopupMessage(project, MessageType.INFO, "Success") })
        }

        createSnippet
                .onErrorComplete { error ->
                    if (error is UserCanceledActionException) {
                        log.info("User canceled snippet creation: ${error.message}")
                    } else {
                        log.error("Failed to create a snippet", error)
                    }
                    return@onErrorComplete true
                }
                .subscribeOn(Schedulers.io())
                .subscribe()

    }

    private fun gatherContext(e: AnActionEvent): SnippetContext? {
        val project = CommonDataKeys.PROJECT.getData(e.dataContext)

        if (project == null || project.isDefault) {
            return null
        } else {
            val editor = CommonDataKeys.EDITOR.getData(e.dataContext)
            val file = CommonDataKeys.VIRTUAL_FILE.getData(e.dataContext)
            val files = CommonDataKeys.VIRTUAL_FILE_ARRAY.getData(e.dataContext)

            if (editor == null && file == null && files == null ||
                    editor != null && editor.document.textLength == 0) {
                return null
            }

            return SnippetContext(project, editor, file, files?.toList())
        }
    }

    private data class SnippetContext(val project: Project,
                                      val editor: Editor?,
                                      val file: VirtualFile?,
                                      val files: List<VirtualFile>?)
}

private class CloudListPopup(clouds: List<BitbucketCloud>,
                             private val action: (BitbucketCloud) -> Unit)
    : BaseListPopupStep<BitbucketCloud>("Select Bitbucket Cloud", clouds) {

    override fun onChosen(selectedValue: BitbucketCloud, finalChoice: Boolean): PopupStep<*>? =
            doFinalStep { action(selectedValue) }

    override fun getIconFor(value: BitbucketCloud?): Icon? {
        return BitbucketLinkyIcons.Bitbucket
    }

    override fun getTextFor(value: BitbucketCloud): String = "${value.name} (${value.baseUri.toString()})"
}
