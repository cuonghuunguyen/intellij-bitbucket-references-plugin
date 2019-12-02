package com.atlassian.bitbucket.rest.server.config

import com.atlassian.bitbucket.LinkyBundle.message
import com.atlassian.bitbucket.rest.auth.PersonalAccessToken
import com.atlassian.bitbucket.rest.server.BitbucketServer
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.MessageDialogBuilder
import com.intellij.openapi.ui.Messages
import java.util.concurrent.CompletableFuture

interface PersonalAccessTokenConfigurer {
    fun configurePersonalAccessToken(
        server: BitbucketServer,
        actionDescription: String
    ): CompletableFuture<PersonalAccessToken?>
}

class DefaultPersonalAccessTokenConfigurer(
    private val project: Project,
    private val personalAccessTokenHolder: PersonalAccessTokenHolder
) : PersonalAccessTokenConfigurer {

    override fun configurePersonalAccessToken(
        server: BitbucketServer,
        actionDescription: String
    ): CompletableFuture<PersonalAccessToken?> {
        if (userWantsToConfigureAuth(actionDescription)) {
            val dialog = BitbucketServerLoginDialog(project, server)
            if (dialog.showAndGet()) {
                personalAccessTokenHolder.savePersonalAccessToken(server, PersonalAccessToken(dialog.token))
            }
        }
        return CompletableFuture.completedFuture(null)
    }

    private fun userWantsToConfigureAuth(actionDescription: String): Boolean =
        Messages.YES == MessageDialogBuilder
            .yesNo(
                message("authentication.required.title"),
                message("personal.access.token.authentication.required.text", actionDescription)
            )
            .yesText(message("personal.access.token.authentication.required.configure.button.label"))
            .noText(message("authentication.required.cancel.button.label"))
            .project(project)
            .show()

}
