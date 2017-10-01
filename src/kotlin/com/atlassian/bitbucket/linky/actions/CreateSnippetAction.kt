package com.atlassian.bitbucket.linky.actions

import com.atlassian.bitbucket.linky.Constants.LOGGER_NAME
import com.atlassian.bitbucket.linky.hosting.BitbucketCloud
import com.atlassian.bitbucket.linky.rest.BitbucketRestClientProvider
import com.atlassian.bitbucket.linky.rest.NoCredentialsException
import com.atlassian.bitbucket.linky.rest.oauth.BitbucketCloudOAuthConfigurer
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.components.ServiceManager
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.MessageType
import com.intellij.openapi.vfs.VirtualFile
import rx.Completable
import rx.Single
import rx.schedulers.Schedulers
import java.net.URI
import java.util.*


private val log = Logger.getInstance(LOGGER_NAME)

class CreateSnippetAction : DumbAwareAction() {

    override fun update(e: AnActionEvent) {
        e.presentation.isEnabledAndVisible = gatherContext(e) != null
    }

    override fun actionPerformed(e: AnActionEvent) {
        val ctx = gatherContext(e) ?: return

        val restClientProvider = ServiceManager.getService(ctx.project, BitbucketRestClientProvider::class.java)

        val bitbucketDotOrg = BitbucketCloud(UUID.randomUUID(), URI.create("https://bitbucket.org/"))

        Single.fromCallable { restClientProvider.bitbucketCloudRestClient(bitbucketDotOrg, true) }
                .flatMapCompletable { it.testConnectivity() }
                .andThen(Completable.fromAction { showStatusBarPopupMessage(ctx.project, MessageType.INFO, "Success") })
                .onErrorResumeNext { error ->
                    return@onErrorResumeNext if (error is NoCredentialsException) {
                        val cloudOAuthConfigurer = ServiceManager.getService(ctx.project, BitbucketCloudOAuthConfigurer::class.java)
                        cloudOAuthConfigurer.configureOAuth(bitbucketDotOrg, { Completable.fromAction { openUriInBrowser(ctx.project, it, false) } })
                                .andThen(Single.fromCallable { restClientProvider.bitbucketCloudRestClient(bitbucketDotOrg, true) })
                                .flatMapCompletable { it.testConnectivity() }
                    } else {
                        Completable.fromAction {
                            error.printStackTrace()
                            showStatusBarPopupMessage(ctx.project, MessageType.ERROR, "Error: ${error}")
                        }
                    }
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
