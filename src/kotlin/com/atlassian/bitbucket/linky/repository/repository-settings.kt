package com.atlassian.bitbucket.linky.repository

import com.atlassian.bitbucket.linky.BitbucketRepository
import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.util.attribute
import org.jdom.Element
import java.util.concurrent.ConcurrentHashMap

enum class SettingKey(val key: String) {
    PULL_REQUEST_DEFAULT_TARGET_BRANCH_NAME("pull_request_default_target_branch_name")
}

interface BitbucketRepositorySettings {
    fun getProperty(bitbucketRepository: BitbucketRepository, key: SettingKey, defaultValue: String? = null): String?
    fun setProperty(bitbucketRepository: BitbucketRepository, key: SettingKey, value: String)
    fun removeProperty(bitbucketRepository: BitbucketRepository, key: SettingKey)
}

@State(name = "BitbucketRepositoryProperties", storages = arrayOf(Storage("bitbucket-repo-properties.xml")))
class DefaultRepositorySettings : BitbucketRepositorySettings, PersistentStateComponent<Element> {
    private val properties: MutableMap<String, MutableMap<String, String>> = ConcurrentHashMap()

    override fun getProperty(bitbucketRepository: BitbucketRepository, key: SettingKey, defaultValue: String?) =
            properties[bitbucketRepository.repository.getRelativePathInProject()]?.get(key.key) ?: defaultValue

    override fun setProperty(bitbucketRepository: BitbucketRepository, key: SettingKey, value: String) {
        val repoKey = bitbucketRepository.repository.getRelativePathInProject()
        var repoSettings = properties[repoKey]
        if (repoSettings == null) {
            repoSettings = mutableMapOf()
            properties.put(repoKey, repoSettings)
        }
        repoSettings.put(key.key, value)
    }

    override fun removeProperty(bitbucketRepository: BitbucketRepository, key: SettingKey) {
        properties[bitbucketRepository.repository.getRelativePathInProject()]?.remove(key.key)
    }

    override fun getState(): Element {
        return Element("BitbucketRepositoryProperties").apply {
            properties.forEach { entry ->
                if (entry.value.isNotEmpty()) {
                    addContent(Element("repository").apply {
                        attribute("relativeRootPath", entry.key)
                        addContent(Element("properties").apply {
                            entry.value.forEach { property ->
                                addContent(Element("property").apply {
                                    attribute("name", property.key)
                                    addContent(property.value)
                                })
                            }
                        })
                    })
                }
            }
        }
    }

    override fun loadState(element: Element) {
        properties.clear()
        element.getChildren("repository")
                .forEach {
                    val repoProperties = ConcurrentHashMap<String, String>()
                    it.getChild("properties")
                            .getChildren("property")
                            .forEach { repoProperties.put(it.getAttributeValue("name"), it.value) }
                    properties.put(it.getAttributeValue("relativeRootPath"), repoProperties)
                }
    }
}
