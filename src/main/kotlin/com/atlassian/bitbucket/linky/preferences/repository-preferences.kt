package com.atlassian.bitbucket.linky.preferences

import com.atlassian.bitbucket.linky.repository.getRelativePathInProject
import com.intellij.dvcs.repo.Repository
import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.components.service
import com.intellij.openapi.util.text.StringUtil.escapeXmlEntities
import com.intellij.openapi.util.text.StringUtil.unescapeXmlEntities
import org.jdom.Element

fun Repository.preferences() = object : Preferences {
    private val preferencesState = project.service<RepositoryPreferencesState>()

    override fun getProperty(key: String, defaultValue: String?): String? =
        preferencesState.properties.getOrDefault(getRelativePathInProject() to key, defaultValue)

    override fun setProperty(key: String, value: String) {
        preferencesState.properties[getRelativePathInProject() to key] = value
    }

    override fun removeProperty(key: String) {
        preferencesState.properties.remove(getRelativePathInProject() to key)
    }
}

@State(name = "BitbucketRepositoryProperties", storages = arrayOf(Storage("bitbucket-repo-properties.xml")))
class RepositoryPreferencesState : PersistentStateComponent<Element> {

    internal val properties = mutableMapOf<Pair<String, String>, String>()

    override fun getState(): Element {
        return Element("BitbucketRepositoryProperties").apply {
            // Properties are stored under repository element, so regroup them here TODO refactor storage?
            properties.keys.groupBy { (relativePath, _) -> relativePath }
                    .forEach { (relativePath, keys) ->
                        addContent(Element("repository").apply {
                            setAttribute("relativeRootPath", relativePath)
                            addContent(Element("properties").apply {
                                keys.forEach { key ->
                                    val value = properties[key]
                                    if (value != null) {
                                        addContent(Element("property").apply {
                                            setAttribute("name", key.second)
                                            addContent(escapeXmlEntities(value))
                                        })
                                    }
                                }
                            })
                        })
                    }
        }
    }

    override fun loadState(element: Element) {
        properties.clear()
        element.getChildren("repository")
                .forEach { repoElement ->
                    val relativePath = repoElement.getAttributeValue("relativeRootPath")
                    repoElement.getChild("properties")
                            .getChildren("property")
                            .forEach {
                                val propertyName = it.getAttributeValue("name")
                                val propertyValue = it.value
                                properties[relativePath to propertyName] = unescapeXmlEntities(propertyValue)
                            }
                }
    }
}
