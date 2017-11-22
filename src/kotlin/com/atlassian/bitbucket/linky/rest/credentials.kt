package com.atlassian.bitbucket.linky.rest

import com.atlassian.bitbucket.cloud.rest.BitbucketCloudInstance
import com.atlassian.bitbucket.linky.hosting.baseUri
import com.intellij.credentialStore.CredentialAttributes

// To be removed after migration to the newer IntelliJ Community, see com.intellij.credentialStore.CredentialAttributes
const val SERVICE_NAME_PREFIX = "IntelliJ Platform"

fun generateServiceName(subsystem: String, key: String) = "$SERVICE_NAME_PREFIX $subsystem — $key"

fun accessTokenCredentialAttributes(cloud: BitbucketCloudInstance) = credentialAttributes(cloud, "access token")
fun refreshTokenCredentialAttributes(cloud: BitbucketCloudInstance) = credentialAttributes(cloud, "refresh token")
fun usernameCredentialAttributes(cloud: BitbucketCloudInstance) = credentialAttributes(cloud, "username")

private fun credentialAttributes(cloud: BitbucketCloudInstance, type: String): CredentialAttributes =
        CredentialAttributes(generateServiceName("Linky", "$type - ${cloud.baseUri}"), null, null, false)
