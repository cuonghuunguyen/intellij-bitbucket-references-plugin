package com.atlassian.bitbucket.linky.stats

import com.atlassian.bitbucket.linky.Constants
import com.atlassian.bitbucket.linky.SETTINGS_STORAGE_FILE
import com.atlassian.bitbucket.linky.coroutines.Background
import com.atlassian.bitbucket.linky.utils.getString
import com.intellij.concurrency.JobScheduler
import com.intellij.openapi.application.ApplicationInfo
import com.intellij.openapi.application.ApplicationNamesInfo
import com.intellij.openapi.components.*
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.util.SystemInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.jdom.Element
import java.time.Duration
import java.time.Instant
import java.util.*
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import kotlin.coroutines.CoroutineContext

private val log = Logger.getInstance(Constants.LOGGER_NAME)

// Slightly delay analytics after busy IDE startup time
private val REPORT_ANALYTICS_INITIAL_DELAY = Duration.ofMinutes(1)
// Stats are saved locally together with all configuration options,
// so there's no need to report them frequently
private val REPORT_ANALYTICS_DELAY = Duration.ofHours(1)

class LinkyAnalyticsService(private val amplitudeClient: AmplitudeClient) : ApplicationComponent, CoroutineScope {

    override val coroutineContext: CoroutineContext get() = Background

    private val linkyVersion: String = javaClass.classLoader
            .getResourceAsStream("/META-INF/plugin.xml")
            .bufferedReader()
            .lines()
            .map { it.trim() }
            .filter { it.startsWith("<version>") && it.endsWith("</version>") }
            .findFirst()
            .map { it.substring(9, it.length - 10) }
            .orElse("unknown")

    private var scheduled: ScheduledFuture<*>? = null

    override fun getComponentName(): String = "BitbucketLinkyAnalytics"

    override fun initComponent() {
        scheduled = JobScheduler.getScheduler().scheduleWithFixedDelay(
                { attemptToSendAnalytics() },
                REPORT_ANALYTICS_INITIAL_DELAY.toMillis(),
                REPORT_ANALYTICS_DELAY.toMillis(),
                TimeUnit.MILLISECONDS)
    }

    override fun disposeComponent() {
    }

    private fun attemptToSendAnalytics() = launch {
        sendAnalytics { reportInstalled() }
        sendAnalytics { reportEvents() }
    }

    private suspend fun sendAnalytics(send: suspend () -> Unit) {
        try {
            send()
        } catch (e: AmplitudeException) {
            log.debug("Failed to send analytics", e)
        } catch (e: Exception) {
            log.warn("Failed to send analytics", e)
        }
    }

    private suspend fun reportInstalled() {
        val instance = service<LinkyInstanceState>()
        if (linkyVersion != instance.versionReported) {
            val installedEvent = createEvent("InstalledVersion")
            amplitudeClient.sendEvents(listOf(installedEvent))
            instance.versionReported = linkyVersion
        }
    }

    private suspend fun reportEvents() {
        val statsService = service<UsageLog>() as MutableUsageLog
        // TODO check consent
        val events = statsService.getEvents()
        // Amplitude allows no more than 10 events per second for a given user
        events.chunked(10)
                .map { eventsChunk ->
                    val amplitudeEvents = eventsChunk.map {
                        createEvent(it.event, it.timestamp, eventProperties = it.attributes + mapOf("place" to it.place))
                    }
                    amplitudeClient.sendEvents(amplitudeEvents)
                    statsService.removeEvents(eventsChunk)
                }
    }

    private fun createEvent(eventType: String,
                            timestamp: Instant = Instant.now(),
                            eventProperties: Map<String, String> = mapOf(),
                            userProperties: Map<String, String> = mapOf()): AmplitudeEvent {
        return with(service<ApplicationInfo>()) {
            AmplitudeEvent(
                    deviceId = service<LinkyInstanceState>().instanceIdentifier,
                    eventType = eventType,
                    time = timestamp,
                    platform = ApplicationNamesInfo.getInstance().fullProductName,
                    appVersion = linkyVersion,
                    osName = SystemInfo.OS_NAME,
                    osVersion = SystemInfo.OS_VERSION,
                    eventProperties = eventProperties + Pair("platform_version", "$fullVersion ${build.asString()}"),
                    userProperties = userProperties
            )
        }
    }
}

@State(name = "Instance", storages = [Storage(SETTINGS_STORAGE_FILE)])
class LinkyInstanceState : PersistentStateComponent<Element> {
    internal var instanceIdentifier: String = UUID.randomUUID().toString()
        private set
    internal var versionReported: String? = null

    override fun getState() =
            Element("state").apply {
                setAttribute("id", instanceIdentifier)
                if (versionReported != null) {
                    setAttribute("version", versionReported)
                }
            }

    override fun loadState(element: Element) {
        instanceIdentifier = element.getString("id") ?: instanceIdentifier
        versionReported = element.getString("version")
    }
}
