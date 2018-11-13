package com.atlassian.bitbucket.linky.stats

import com.google.gson.FieldNamingPolicy
import com.google.gson.GsonBuilder
import com.google.gson.JsonPrimitive
import com.google.gson.JsonSerializer
import com.intellij.util.net.IdeHttpClientHelpers
import com.intellij.util.net.ssl.CertificateManager
import kotlinx.coroutines.experimental.IO
import kotlinx.coroutines.experimental.async
import org.apache.http.StatusLine
import org.apache.http.client.config.RequestConfig
import org.apache.http.client.entity.UrlEncodedFormEntity
import org.apache.http.client.methods.HttpPost
import org.apache.http.config.ConnectionConfig
import org.apache.http.impl.client.CloseableHttpClient
import org.apache.http.impl.client.HttpClients
import org.apache.http.message.BasicNameValuePair
import org.jetbrains.io.mandatory.NullCheckingFactory
import java.io.IOException
import java.time.Duration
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

private const val AMPLITUDE_API_KEY = "35c5a9fae64c76956f586bc0f97dc0a8"
//private const val AMPLITUDE_API_URL = "https://api.amplitude.com/httpapi"
private const val AMPLITUDE_API_URL = "http://requestbin.fullcontact.com/1b7s4v61"
private val CONNECTION_TIMEOUT = Duration.ofSeconds(30)

class DefaultAmplitudeClient : AmplitudeClient {

    private val gson = createGson()

    override suspend fun sendEvents(events: Collection<AmplitudeEvent>) {
        if (events.isEmpty()) return

        val eventsJson = events.joinToString(
                separator = ",", prefix = "[", postfix = "]", transform = { gson.toJson(it) })

        val data = listOf(
                BasicNameValuePair("api_key", AMPLITUDE_API_KEY),
                BasicNameValuePair("event", eventsJson)
        )

        val request = HttpPost(AMPLITUDE_API_URL)
        request.entity = UrlEncodedFormEntity(data, Charsets.UTF_8)

        fun error(message: String, cause: Throwable? = null): Nothing = throw AmplitudeException(message, cause)

        // TODO background this on IO
        try {
            val response = createClient().execute(request)
            val statusLine = response.statusLine
            when {
                statusLine == null -> error("No status line in response from Amplitude")
                !isSuccessful(statusLine) ->
                    error("Got ${statusLine.statusCode} error response from Amplitude: ${statusLine.reasonPhrase}")
            }
        } catch (e: IOException) {
            error("Failed to request Amplitude", e)
        }
    }
}


private fun createClient(): CloseableHttpClient =
        HttpClients.custom()
                .setDefaultRequestConfig(createRequestConfig())
                .setDefaultConnectionConfig(createConnectionConfig())
                .setSSLContext(CertificateManager.getInstance().sslContext)
                .build()

private fun createRequestConfig(): RequestConfig =
        with(RequestConfig.custom()) {
            setConnectTimeout(CONNECTION_TIMEOUT.toMillis().toInt())
            setSocketTimeout(CONNECTION_TIMEOUT.toMillis().toInt())
            IdeHttpClientHelpers.ApacheHttpClient4.setProxyForUrlIfEnabled(this, AMPLITUDE_API_URL)
            return build()
        }

private fun createConnectionConfig(): ConnectionConfig = ConnectionConfig.custom()
        .setCharset(Charsets.UTF_8)
        .build()

private fun createGson() = GsonBuilder()
        .setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES)
        .registerTypeAdapterFactory(NullCheckingFactory.INSTANCE)
        .registerTypeAdapter(Instant::class.java, JsonSerializer<Instant> { instant, _, _ ->
            JsonPrimitive(instant.toEpochMilli())
        })
        .create()

private fun isSuccessful(statusLine: StatusLine) = statusLine.statusCode / 100 == 2
