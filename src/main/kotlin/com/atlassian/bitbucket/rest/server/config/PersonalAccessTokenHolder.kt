package com.atlassian.bitbucket.rest.server.config

import com.atlassian.bitbucket.linky.hosting.uuid
import com.atlassian.bitbucket.linky.rest.generateServiceName
import com.atlassian.bitbucket.rest.auth.PersonalAccessToken
import com.atlassian.bitbucket.rest.server.BitbucketServer
import com.intellij.credentialStore.CredentialAttributes
import com.intellij.credentialStore.Credentials
import com.intellij.ide.passwordSafe.PasswordSafe

interface PersonalAccessTokenHolder {
    fun getPersonalAccessToken(instance: BitbucketServer): PersonalAccessToken?
    fun savePersonalAccessToken(instance: BitbucketServer, personalAccessToken: PersonalAccessToken)
}

class DefaultPersonalAccessTokenHolder(private val passwordSafe: PasswordSafe) : PersonalAccessTokenHolder {

    override fun getPersonalAccessToken(instance: BitbucketServer): PersonalAccessToken? =
        passwordSafe.getPassword(credentialsAttributes(instance))
            ?.let { PersonalAccessToken(it) }

    override fun savePersonalAccessToken(instance: BitbucketServer, personalAccessToken: PersonalAccessToken) {
        passwordSafe.set(credentialsAttributes(instance), Credentials(instance.uuid.toString(), personalAccessToken.value))
    }

    private fun credentialsAttributes(server: BitbucketServer): CredentialAttributes {
        val name = server.uuid.toString()
        return CredentialAttributes(generateServiceName("Bitbucket Server $name"), name, null, false)
    }
}
