package com.atlassian.bitbucket.linky.hosting

import com.atlassian.bitbucket.cloud.rest.BitbucketCloudInstance
import com.atlassian.bitbucket.cloud.rest.CustomInstance
import com.atlassian.bitbucket.cloud.rest.Production
import com.atlassian.bitbucket.cloud.rest.Staging
import com.atlassian.bitbucket.linky.Constants.LOGGER_NAME
import com.atlassian.bitbucket.linky.UriScheme
import com.atlassian.bitbucket.linky.UriScheme.HTTP
import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.diagnostic.Logger
import org.jdom.Element
import java.lang.IllegalStateException
import java.net.URI
import java.util.*
import java.util.function.Function

private val log = Logger.getInstance(LOGGER_NAME)

@State(name = "BitbucketCloudRegistry", storages = arrayOf(Storage("bitbucket-cloud-registry.xml")))
class DefaultBitbucketCloudRegistry : BitbucketCloudRegistry, PersistentStateComponent<Element> {
    private val lookupMap: MutableMap<BitbucketCloudCoordinates, BitbucketCloudInstance> = mutableMapOf()
    private val instances = listOf(Production, Staging).associateBy { it.name }

    override fun add(scheme: UriScheme, hostname: String, port: Int, cloud: BitbucketCloudInstance) {
        if (cloud !is CustomInstance) {
            lookupMap.putIfAbsent(BitbucketCloudCoordinates(scheme, hostname, port), cloud)
        }
    }

    override fun lookup(scheme: UriScheme, hostname: String, port: Int) =
            lookupMap[BitbucketCloudCoordinates(scheme, hostname, port)]

    override fun isStagingDiscovered() = lookupMap.values.contains(Staging)

    override fun getState() =
            Element("BitbucketCloudRegistry").apply {
                addContent(Element("lookup").apply {
                    lookupMap.toSortedMap().forEach { e ->
                        addContent(Element("record").apply {
                            setAttribute("scheme", e.key.scheme.toString())
                            setAttribute("hostname", e.key.hostname)
                            setAttribute("port", e.key.port.toString())
                            setAttribute("instance", e.value.name)
                        })
                    }
                })
            }

    override fun loadState(element: Element) {
        // Load a map of old UUID to Cloud instances
        val oldInstances = loadInstances(element) {
            val uuid = it.getUuid("uuid")
            val baseUri = it.getUri("baseUri")
            if (uuid == null || baseUri == null) null else uuid to BitbucketCloudInstance.forUrl(baseUri)
        }?.toMap() ?: emptyMap()

        lookupMap.clear()
        element.getChild("lookup").getChildren("record")
                .forEach { e ->
                    val uriScheme = e.getUriScheme("scheme")
                    val hostname = e.getString("hostname")
                    val port = e.getInt("port")
                    val instance =
                            e.getUuid("uuid")?.let { oldInstances[it] } ?:
                                    e.getString("instance")?.let { instances[it] }

                    if (uriScheme != null && hostname != null && port != null && instance != null) {
                        lookupMap.put(BitbucketCloudCoordinates(uriScheme, hostname, port), instance)
                    }
                }
    }

    data class BitbucketCloudCoordinates(val scheme: UriScheme = HTTP, val hostname: String, val port: Int) : Comparable<BitbucketCloudCoordinates> {
        override fun compareTo(other: BitbucketCloudCoordinates) =
                Comparator.comparing(Function<BitbucketCloudCoordinates, String> { t -> t.hostname })
                        .thenComparing { t -> t.port }
                        .thenComparing { t -> t.scheme }
                        .compare(this, other)
    }
}

@State(name = "BitbucketServerRegistry", storages = arrayOf(Storage("bitbucket-server-registry.xml")))
class DefaultBitbucketServerRegistry : BitbucketServerRegistry, PersistentStateComponent<Element> {
    private val hostings: MutableMap<UUID, BitbucketServer> = mutableMapOf()
    private val lookupMap: MutableMap<BitbucketServerCoordinates, UUID> = mutableMapOf()

    override fun add(scheme: UriScheme, hostname: String, port: Int, path: String, uri: URI): BitbucketServer {
        return lookupMap.computeIfAbsent(BitbucketServerCoordinates(scheme, hostname, port, path)) {
            UUID.randomUUID().also { uuid -> hostings[uuid] = BitbucketServer(uuid, uri) }
        }.let { hostings.getOrElse(it, { throw IllegalStateException("Unknown Server with UUID '$it'") }) }
    }

    override fun lookup(scheme: UriScheme, hostname: String, port: Int, path: String) =
            lookupMap[BitbucketServerCoordinates(scheme, hostname, port, path)]
                    ?.let { hostings[it] }

    override fun getState() =
            Element("BitbucketServerRegistry").apply {
                addContent(Element("instances").apply {
                    hostings.toSortedMap().forEach { e ->
                        addContent(Element("instance").apply {
                            setAttribute("uuid", e.key.toString())
                            setAttribute("baseUri", e.value.baseUri.toString())
                        })
                    }
                })
                addContent(Element("lookup").apply {
                    lookupMap.toSortedMap().forEach { e ->
                        addContent(Element("record").apply {
                            setAttribute("scheme", e.key.scheme.toString())
                            setAttribute("hostname", e.key.hostname)
                            setAttribute("port", e.key.port.toString())
                            setAttribute("path", e.key.path)
                            setAttribute("uuid", e.value.toString())
                        })
                    }
                })
            }

    override fun loadState(element: Element) {
        hostings.clear()
        loadInstances(element) {
            val uuid = it.getUuid("uuid")
            val baseUri = it.getUri("baseUri")
            if (uuid != null && baseUri != null) BitbucketServer(uuid, baseUri) else null
        }?.forEach { server ->
            hostings[server.id] = server
        }

        lookupMap.clear()
        element.getChild("lookup").getChildren("record")
                .forEach {
                    val uriScheme = it.getUriScheme("scheme")
                    val hostname = it.getString("hostname")
                    val port = it.getInt("port")
                    val path = it.getString("path")
                    val uuid = it.getUuid("uuid")
                    if (uriScheme != null && hostname != null && port != null && path != null && uuid != null) {
                        lookupMap.put(BitbucketServerCoordinates(uriScheme, hostname, port, path), uuid)
                    }
                }
    }

    data class BitbucketServerCoordinates(val scheme: UriScheme = HTTP, val hostname: String, val port: Int, val path: String) : Comparable<BitbucketServerCoordinates> {
        override fun compareTo(other: BitbucketServerCoordinates) =
                Comparator.comparing(Function<BitbucketServerCoordinates, String> { t -> t.hostname })
                        .thenComparing { t -> t.path }
                        .thenComparing { t -> t.port }
                        .thenComparing { t -> t.scheme }
                        .compare(this, other)
    }
}

private fun <T : Any> loadInstances(element: Element, createInstance: (Element) -> T?) =
        element.getChild("instances")
                ?.getChildren("instance")
                ?.mapNotNull { createInstance.invoke(it) }

private fun Element.getString(attributeName: String): String? = this.getAttributeValue(attributeName)

private fun Element.getInt(attributeName: String) = this.getAttributeValue(attributeName)?.let {
    try {
        if (it.isNotBlank()) it.toInt() else 0
    } catch (e: NumberFormatException) {
        log.warn("Malformed integer '$it' in the saved state")
        return null
    }
}

private fun Element.getUri(attributeName: String) = this.getAttributeValue(attributeName)?.let {
    try {
        URI.create(it)
    } catch (e: IllegalArgumentException) {
        log.warn("Malformed URI '$it' in the saved state")
        return null
    }
}

private fun Element.getUriScheme(attributeName: String) = this.getAttributeValue(attributeName)?.let {
    try {
        UriScheme.valueOf(it.toUpperCase())
    } catch (e: IllegalArgumentException) {
        log.warn("Unknown URI scheme '$it' in the saved state")
        return null
    }
}

private fun Element.getUuid(attributeName: String) = this.getAttributeValue(attributeName)?.let {
    try {
        UUID.fromString(it)
    } catch (e: IllegalArgumentException) {
        log.warn("Malformed UUID '$it' in the saved state")
        return null
    }
}
