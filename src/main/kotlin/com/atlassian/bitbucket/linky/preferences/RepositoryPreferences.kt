package com.atlassian.bitbucket.linky.preferences

import com.intellij.dvcs.repo.Repository
import com.intellij.openapi.extensions.ExtensionPointName

interface RepositoryPreferences {
    fun preferences(repository: Repository): Preferences?

    companion object {
        val EP_NAME =
            ExtensionPointName.create<RepositoryPreferences>("com.atlassian.bitbucket.linky.repositoryPreferences")
    }
}

fun Repository.preferences(): Preferences =
    RepositoryPreferences.EP_NAME.extensions
        .mapNotNull { it.preferences(this) }
        .firstOrNull()
        ?: throw IllegalStateException("No preferences for repository ${this.toLogString()}")

fun String.parseKeyValue(): Pair<String, String>? {
    val kv = split('=', limit = 2)
    return when (kv.size) {
        2 -> kv[0].trim() to kv[1].trim()
        else -> null
    }
}

// TODO migrate from current storage, replace _ with -

//fun Repository.preferences() = object : Preferences {
//    private val preferencesState = project.service<RepositoryPreferencesState>()
//
//    override fun getProperty(key: String, defaultValue: String?): String? =
//        preferencesState.properties.getOrDefault(getRelativePathInProject() to key, defaultValue)
//
//    override fun setProperty(key: String, value: String) {
//        preferencesState.properties[getRelativePathInProject() to key] = value
//    }
//
//    override fun removeProperty(key: String) {
//        preferencesState.properties.remove(getRelativePathInProject() to key)
//    }
//}
