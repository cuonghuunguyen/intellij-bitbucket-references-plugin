package com.atlassian.bitbucket.linky.stats

import com.atlassian.bitbucket.linky.utils.getString
import com.atlassian.bitbucket.linky.utils.getTimestamp
import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import org.jdom.Element
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter.ISO_OFFSET_DATE_TIME
import java.util.concurrent.ConcurrentLinkedQueue

data class UsageEvent(val event: String,
                      val place: String,
                      val timestamp: OffsetDateTime,
                      val attributes: Map<String, String>)

interface UsageStatistics {
    fun event(event: String, place: String, attributes: Map<String, Any> = emptyMap())
}

interface MutableUsageStatistics {
    fun getStats(): List<UsageEvent>

    fun removeEvents(eventsToRemove: List<UsageEvent>)
}

@State(name = "BitbucketLinkyStats", storages = [Storage("bitbucket-linky-stats.xml")])
class UsageStatisticsState : UsageStatistics, MutableUsageStatistics, PersistentStateComponent<Element> {

    private val events = ConcurrentLinkedQueue<UsageEvent>()

    override fun event(event: String, place: String, attributes: Map<String, Any>) {
        events.add(UsageEvent(event, place, Instant.now().atOffset(ZoneOffset.UTC), attributes.mapValues { it.value.toString() }))
    }

    override fun getStats(): List<UsageEvent> = events.toList()

    override fun removeEvents(eventsToRemove: List<UsageEvent>) {
        events.removeAll(eventsToRemove)
    }

    override fun getState() =
            Element("BitbucketLinkyUsageStats").apply {
                events.forEach { event ->
                    addContent(Element("event").apply {
                        setAttribute("name", event.event)
                        setAttribute("place", event.place)
                        setAttribute("timestamp", event.timestamp.format(ISO_OFFSET_DATE_TIME))
                        event.attributes.forEach { attribute ->
                            addContent(Element("attribute").apply {
                                setAttribute("name", attribute.key)
                                text = attribute.value
                            })
                        }
                    })
                }
            }

    override fun loadState(element: Element) {
        events.clear()
        element.getChildren("event")
                .forEach { e ->
                    val event = e.getString("name")
                    val place = e.getString("place")
                    val timestamp = e.getTimestamp("timestamp", ISO_OFFSET_DATE_TIME)
                    val attributes = e.getChildren("attribute")
                            .mapNotNull {
                                val name = it.getString("name")
                                val value = it.text
                                when {
                                    name != null && value != null -> name to value
                                    else -> null
                                }
                            }
                            .toMap()
                    if (event != null && place != null && timestamp != null) {
                        events.add(UsageEvent(event, place, timestamp, attributes))
                    }
                }
    }
}
