package com.atlassian.bitbucket.linky.rest

import com.atlassian.bitbucket.linky.hosting.BitbucketCloud
import com.intellij.credentialStore.CredentialAttributes

// To be removed after migration to the newer IntelliJ Community, see com.intellij.credentialStore.CredentialAttributes
const val SERVICE_NAME_PREFIX = "IntelliJ Platform"

fun generateServiceName(subsystem: String, key: String) = "$SERVICE_NAME_PREFIX $subsystem — $key"

fun accessTokenCredentialAttributes(cloud: BitbucketCloud) = credentialAttributes(cloud, "access token")
fun refreshTokenCredentialAttributes(cloud: BitbucketCloud) = credentialAttributes(cloud, "refresh token")
fun usernameCredentialAttributes(cloud: BitbucketCloud) = credentialAttributes(cloud, "username")

private fun credentialAttributes(cloud: BitbucketCloud, type: String): CredentialAttributes {
    return CredentialAttributes(generateServiceName("Linky", "$type - ${cloud.baseUri}"), null, null, false)
}
