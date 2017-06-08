package com.atlassian.bitbucket.linky.hosting

import com.intellij.ide.passwordSafe.PasswordSafe
import com.intellij.openapi.project.Project

interface HostingCredentialsRegistry {
    fun getCredentials(hosting: Hosting): Credentials?
    fun setCredentials(hosting: Hosting, credentials: Credentials)
    fun removeCredentials(hosting: Hosting)
}

data class Credentials(val username: String, val password: String)

class DefaultHostingCredentialsRegistry(private val project: Project,
                                        private val passwordSafe: PasswordSafe) : HostingCredentialsRegistry {

    override fun getCredentials(hosting: Hosting): Credentials? {
        val username = passwordSafe.getPassword(project, DefaultHostingCredentialsRegistry::class.java, usernameKey(hosting)) ?: return null
        val password = passwordSafe.getPassword(project, DefaultHostingCredentialsRegistry::class.java, passwordKey(hosting)) ?: return null
        return Credentials(username, password)
    }

    override fun setCredentials(hosting: Hosting, credentials: Credentials) {
        passwordSafe.storePassword(project, DefaultHostingCredentialsRegistry::class.java, usernameKey(hosting), credentials.username)
        passwordSafe.storePassword(project, DefaultHostingCredentialsRegistry::class.java, passwordKey(hosting), credentials.password)
    }

    override fun removeCredentials(hosting: Hosting) {
        passwordSafe.removePassword(project, DefaultHostingCredentialsRegistry::class.java, usernameKey(hosting))
        passwordSafe.removePassword(project, DefaultHostingCredentialsRegistry::class.java, passwordKey(hosting))
    }

    private fun usernameKey(hosting: Hosting) = "username@${hosting.id}"
    private fun passwordKey(hosting: Hosting) = "password@${hosting.id}"
}
