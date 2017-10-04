package com.atlassian.bitbucket.linky.actions.authenticated

import com.atlassian.bitbucket.cloud.rest.oauth.OAuthNotConfiguredException
import com.atlassian.bitbucket.linky.hosting.BitbucketCloud
import com.atlassian.bitbucket.linky.rest.NoCredentialsException
import com.atlassian.bitbucket.linky.rest.oauth.BitbucketCloudOAuthConfigurer
import com.atlassian.bitbucket.linky.rest.oauth.OAuthDeclinedException
import com.atlassian.bitbucket.linky.rest.oauth.TimeoutExpectingOAuthCallbackException
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.MessageDialogBuilder
import com.intellij.openapi.ui.Messages
import icons.BitbucketLinkyIcons
import rx.Completable
import java.util.concurrent.atomic.AtomicReference

interface CloudAuthenticationHelper {
    fun cloudAuthenticatedAction(description: String,
                                 cloud: BitbucketCloud,
                                 action: () -> Completable): Completable
}

class DefaultCloudAuthenticationHelper(private val project: Project,
                                       private val cloudOAuthConfigurer: BitbucketCloudOAuthConfigurer) : CloudAuthenticationHelper {

    override fun cloudAuthenticatedAction(description: String,
                                          cloud: BitbucketCloud,
                                          action: () -> Completable): Completable =
            action().onErrorResumeNext { error ->
                when (error) {
                    is NoCredentialsException, is OAuthNotConfiguredException ->
                        askToConfigureOAuth(description, cloud).andThen(action())
                    else -> Completable.error(error)
                }
            }

    private fun askToConfigureOAuth(description: String, cloud: BitbucketCloud): Completable =
            if (userWantsToConfigureOAuth(description)) {
                cloudOAuthConfigurer.configureOAuth(cloud)
                        .onErrorResumeNext { error ->
                            when (error) {
                                is TimeoutExpectingOAuthCallbackException, is OAuthDeclinedException ->
                                    Completable.error(UserCanceledActionException(error.message ?: "User aborted OAuth configuration"))
                                else -> Completable.error(error)
                            }
                        }
            } else {
                Completable.error(UserCanceledActionException("User refused to grant Linky access to Bitbucket Cloud"))
            }

    private fun userWantsToConfigureOAuth(actionDescription: String): Boolean {
        val userWantsToConfigureOAuth = AtomicReference<Boolean>()
        ApplicationManager.getApplication().invokeAndWait {
            val result = MessageDialogBuilder
                    .yesNo("Authentication required",
                            """|Linky needs to access Bitbucket on your behalf to $actionDescription.
                               |
                               |You will be navigated to Bitbucket in your browser where you can check the details and grant Linky access.
                               |
                               |Do you like to configure OAuth access now?
                            """.trimMargin())
                    .yesText("Configure OAuth")
                    .noText("Cancel")
                    .icon(BitbucketLinkyIcons.Bitbucket) // TODO Linky icon?
                    .project(project)
                    .show()
            userWantsToConfigureOAuth.set(result == Messages.YES)
        }
        return userWantsToConfigureOAuth.get()
    }
}

class UserCanceledActionException(message: String) : RuntimeException(message)
