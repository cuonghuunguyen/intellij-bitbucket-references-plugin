package com.atlassian.bitbucket.linky.stats

import com.atlassian.bitbucket.linky.coroutines.IO
import com.atlassian.bitbucket.linky.utils.createHttpClient
import com.atlassian.bitbucket.util.submitForm
import com.google.gson.FieldNamingPolicy
import com.google.gson.GsonBuilder
import com.google.gson.JsonPrimitive
import com.google.gson.JsonSerializer
import io.ktor.client.response.HttpResponse
import io.ktor.http.Parameters
import io.ktor.http.Url
import io.ktor.http.isSuccess
import kotlinx.coroutines.withContext
import org.jetbrains.io.mandatory.NullCheckingFactory
import java.io.IOException
import java.time.Instant

data class AmplitudeEvent(val deviceId: String,
                          val eventType: String,
                          val time: Instant,
                          val platform: String,
                          val appVersion: String,
                          val osName: String,
                          val osVersion: String,
                          val eventProperties: Map<String, String> = mapOf(),
                          val userProperties: Map<String, String> = mapOf())

interface AmplitudeClient {
    @Throws(AmplitudeException::class)
    suspend fun sendEvents(events: Collection<AmplitudeEvent>)
}

class AmplitudeException(message: String? = null, cause: Throwable? = null) : RuntimeException(message, cause)

private const val AMPLITUDE_API_KEY = "f29e96dfe10d70c847f65062891f7533"
private val AMPLITUDE_API_URL = Url("https://api.amplitude.com/httpapi")

class DefaultAmplitudeClient : AmplitudeClient {

    private val gson = createGson()

    override suspend fun sendEvents(events: Collection<AmplitudeEvent>) {
        if (events.isEmpty()) return

        val formData = Parameters.build {
            append("api_key", AMPLITUDE_API_KEY)
            append("event", events.joinToString(separator = ",", prefix = "[", postfix = "]", transform = { gson.toJson(it) }))
        }

        createHttpClient(AMPLITUDE_API_URL).use { client ->
            try {
                val response = withContext(IO) {
                    client.submitForm<HttpResponse>(AMPLITUDE_API_URL, formData)
                }
                val status = response.status
                if (!status.isSuccess()) {
                    throw AmplitudeException("Got ${status.value} error response from Amplitude: ${status.description}")
                }
            } catch (e: IOException) {
                throw AmplitudeException("Failed to request Amplitude", e)
            }
        }
    }
}

private fun createGson() = GsonBuilder()
        .setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES)
        .registerTypeAdapterFactory(NullCheckingFactory.INSTANCE)
        .registerTypeAdapter(Instant::class.java, JsonSerializer<Instant> { instant, _, _ ->
            JsonPrimitive(instant.toEpochMilli())
        })
        .create()
