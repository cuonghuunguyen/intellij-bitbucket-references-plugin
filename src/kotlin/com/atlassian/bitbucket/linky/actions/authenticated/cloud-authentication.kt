package com.atlassian.bitbucket.linky.actions.authenticated

import com.atlassian.bitbucket.cloud.rest.BitbucketCloudApi
import com.atlassian.bitbucket.cloud.rest.BitbucketCloudInstance
import com.atlassian.bitbucket.cloud.rest.oauth.OAuthNotConfiguredException
import com.atlassian.bitbucket.linky.logger
import com.atlassian.bitbucket.linky.rest.BitbucketRestClientProvider
import com.atlassian.bitbucket.linky.rest.NoCredentialsException
import com.atlassian.bitbucket.linky.rest.oauth.BitbucketCloudOAuthConfigurer
import com.atlassian.bitbucket.linky.rest.oauth.OAuthCallbackException
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.MessageDialogBuilder
import com.intellij.openapi.ui.Messages
import java.util.concurrent.atomic.AtomicReference

private val log = logger()

interface CloudAuthenticator {
    operator fun invoke(cloud: BitbucketCloudInstance, actionDescription: String, action: (BitbucketCloudApi, String) -> Unit)
}

class DefaultCloudAuthenticator(private val project: Project,
                                private val restClientProvider: BitbucketRestClientProvider,
                                private val cloudOAuthConfigurer: BitbucketCloudOAuthConfigurer) : CloudAuthenticator {

    operator override fun invoke(cloud: BitbucketCloudInstance, actionDescription: String, action: (BitbucketCloudApi, String) -> Unit) {
        fun configureOAuth(message: String) {
            log.debug(message)
            configureOAuth(cloud, actionDescription)
        }

        try {
            val restClient = restClientProvider.bitbucketCloudRestClient(cloud, true)
            val username = restClientProvider.bitbucketCloudAuthenticatedUsername(cloud)
            action(restClient, username)
        } catch (e: NoCredentialsException) {
            configureOAuth("No credentials for $cloud, trying to configure OAuth...")
        } catch (e: OAuthNotConfiguredException) {
            configureOAuth("OAuth misconfigured for $cloud, trying to re-configure...")
        }
    }

    private fun configureOAuth(cloud: BitbucketCloudInstance, actionDescription: String) {
        if (userWantsToConfigureOAuth(actionDescription)) {
            try {
                cloudOAuthConfigurer.asyncConfigureOAuth(cloud)
            } catch (e: OAuthCallbackException) {
                log.info("User didn't configure OAuth for $cloud: ${e.message}")
            }
        } else {
            log.info("User refused to configure OAuth for $cloud")
        }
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
                    .project(project)
                    .show()
            userWantsToConfigureOAuth.set(result == Messages.YES)
        }
        return userWantsToConfigureOAuth.get()
    }
}
