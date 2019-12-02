package com.atlassian.bitbucket.rest.cloud.config

import com.atlassian.bitbucket.linky.rest.generateServiceName
import com.atlassian.bitbucket.rest.auth.RefreshToken
import com.atlassian.bitbucket.rest.cloud.BitbucketCloud
import com.intellij.credentialStore.CredentialAttributes
import com.intellij.credentialStore.Credentials
import com.intellij.ide.passwordSafe.PasswordSafe

interface RefreshTokenHolder {
    fun getRefreshToken(instance: BitbucketCloud): RefreshToken?

    fun saveRefreshToken(instance: BitbucketCloud, refreshToken: RefreshToken)
}

private const val TOKENS_DELIMITER = " : "

class DefaultRefreshTokenHolder(private val passwordSafe: PasswordSafe) : RefreshTokenHolder {

    override fun getRefreshToken(instance: BitbucketCloud): RefreshToken? {
        val tokenString = passwordSafe.getPassword(credentialsAttributes(instance)) ?: return null
        val refreshToken = tokenString.substringBefore(TOKENS_DELIMITER)
        return RefreshToken(refreshToken)
    }

    override fun saveRefreshToken(instance: BitbucketCloud, refreshToken: RefreshToken) {
        passwordSafe.set(credentialsAttributes(instance), Credentials(instance.name, refreshToken.value))
    }

    private fun credentialsAttributes(cloud: BitbucketCloud): CredentialAttributes {
        val name = cloud.name
        return CredentialAttributes(generateServiceName("Bitbucket Cloud $name"), name, null, false)
    }
}
