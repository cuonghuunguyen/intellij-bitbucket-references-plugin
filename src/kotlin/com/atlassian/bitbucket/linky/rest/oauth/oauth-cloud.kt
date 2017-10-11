package com.atlassian.bitbucket.linky.rest.oauth

import com.atlassian.bitbucket.cloud.rest.BitbucketCloudInstance
import com.atlassian.bitbucket.cloud.rest.oauth.AuthorizationCode
import com.atlassian.bitbucket.cloud.rest.oauth.OAuthException
import com.atlassian.bitbucket.linky.Constants.LOGGER_NAME
import com.atlassian.bitbucket.linky.hosting.BitbucketCloud
import com.atlassian.bitbucket.linky.rest.BitbucketRestClientProvider
import com.atlassian.bitbucket.linky.rest.accessTokenCredentialAttributes
import com.atlassian.bitbucket.linky.rest.refreshTokenCredentialAttributes
import com.atlassian.bitbucket.linky.rest.usernameCredentialAttributes
import com.google.common.util.concurrent.ThreadFactoryBuilder
import com.intellij.ide.BrowserUtil
import com.intellij.ide.passwordSafe.PasswordSafe
import com.intellij.openapi.components.ServiceManager
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.project.Project
import org.eclipse.jetty.server.Request
import org.eclipse.jetty.server.Server
import org.eclipse.jetty.server.handler.AbstractHandler
import rx.Completable
import rx.Single
import rx.subjects.PublishSubject
import java.time.Duration
import java.util.*
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import javax.servlet.http.HttpServletRequest
import javax.servlet.http.HttpServletResponse
import kotlin.concurrent.withLock

private val log = Logger.getInstance(LOGGER_NAME)

private const val SERVER_PORT = 23945

interface BitbucketCloudOAuthConfigurer {
    fun configureOAuth(cloud: BitbucketCloud): Completable
}

class DefaultBitbucketCloudOAuthConfigurer(project: Project,
                                           private val oAuthCallbackListener: OAuthCallbackListener,
                                           private val passwordSafe: PasswordSafe) : BitbucketCloudOAuthConfigurer {
    private val restClientProvider = ServiceManager.getService(project, BitbucketRestClientProvider::class.java)

    override fun configureOAuth(cloud: BitbucketCloud): Completable =
            Single.fromCallable { BitbucketCloudInstance.forUrl(cloud.baseUri).oAuthConsumer }
                    .flatMapCompletable { oAuthConsumer ->
                        val stateToken = UUID.randomUUID().toString()
                        val url = oAuthConsumer.authorizationUrl(stateToken)
                        oAuthCallbackListener.expectOAuthCallback(stateToken, Completable.fromAction { BrowserUtil.browse(url) })
                                .flatMap { authorizationCode ->
                                    restClientProvider.bitbucketCloudOAuthClient(cloud)
                                            .requestOAuthTokens(authorizationCode)
                                }
                                .flatMapCompletable { tokens ->
                                    Completable.fromAction {
                                        passwordSafe.setPassword(accessTokenCredentialAttributes(cloud), tokens.accessToken)
                                        passwordSafe.setPassword(refreshTokenCredentialAttributes(cloud), tokens.refreshToken)
                                    }
                                }
                                .andThen(Single.defer {
                                    restClientProvider.bitbucketCloudRestClient(cloud, true)
                                            .users().self()
                                })
                                .flatMapCompletable { user ->
                                    Completable.fromAction {
                                        passwordSafe.setPassword(usernameCredentialAttributes(cloud), user.username)
                                    }
                                }
                                .doOnError { error ->
                                    when (error) {
                                        is TimeoutExpectingOAuthCallbackException, is OAuthException ->
                                            log.warn("Failed to configure OAuth: ${error.message}")
                                        is OAuthDeclinedException ->
                                            log.info(error.message)
                                        else ->
                                            log.error("Failed to configure OAuth", error)
                                    }
                                }
                    }
}

interface OAuthCallbackListener {
    fun expectOAuthCallback(stateToken: String, onServerReady: Completable): Single<AuthorizationCode>
}

class DefaultOAuthCallbackListener : OAuthCallbackListener {
    private val expectCallbackTimeout = Duration.ofMinutes(20)
    private val expectedCallbacks = ConcurrentHashMap<String, PublishSubject<AuthorizationCode>>()

    private val serverLifecycleLock = ReentrantLock()
    private val server = Server(SERVER_PORT)
    private val cleanupExecutor = Executors.newSingleThreadScheduledExecutor(
            ThreadFactoryBuilder().setNameFormat("oauth-callback-cleanup-%d").setDaemon(true).build())

    init {
        server.handler = object : AbstractHandler() {
            override fun handle(target: String,
                                baseRequest: Request,
                                request: HttpServletRequest,
                                response: HttpServletResponse) {
                baseRequest.isHandled = true

                if (target == "/linky/oauth") {
                    val parameters = baseRequest.parameterMap
                    val stateToken = parameters["state"]?.firstOrNull()
                            ?: return response.replyWith(HttpServletResponse.SC_BAD_REQUEST, "bad_request.html")
                            .also { log.info("Query parameter 'state' is required in OAuth callback request: ${baseRequest.describe()}") }

                    val error = parameters["error"]?.firstOrNull()
                    if (error != null) {
                        if (error == "access_denied") {
                            if (authorizationDeclined(stateToken)) {
                                response.replyWith(HttpServletResponse.SC_OK, "authorization_declined.html")
                            } else {
                                return response.replyWith(HttpServletResponse.SC_BAD_REQUEST, "bad_request.html")
                            }
                        } else {
                            val errorDescription = parameters["error_description"]?.firstOrNull()
                            if (authorizationFailed(stateToken, errorDescription ?: error)) {
                                response.replyWith(HttpServletResponse.SC_OK, "authorization_failed.html")
                            } else {
                                return response.replyWith(HttpServletResponse.SC_BAD_REQUEST, "bad_request.html")
                            }
                        }
                    } else {
                        val code = parameters["code"]?.firstOrNull()
                                ?: return response.replyWith(HttpServletResponse.SC_BAD_REQUEST, "bad_request.html")
                                .also { log.info("Query parameter 'code' is required in OAuth callback request: ${baseRequest.describe()}") }

                        if (authorizationGranted(stateToken, code)) {
                            response.replyWith(HttpServletResponse.SC_OK, "success.html")
                        } else {
                            return response.replyWith(HttpServletResponse.SC_BAD_REQUEST, "bad_request.html")
                        }
                    }

                    cleanupExecutor.schedule({ shutDownServerIfRequired() }, 10, TimeUnit.SECONDS)
                } else {
                    return response.replyWith(HttpServletResponse.SC_NOT_FOUND, "not_found.html")
                            .also { log.warn("Unrecognized HTTP request: '${baseRequest.method} ${baseRequest.httpURI}'") }
                }
            }
        }
    }

    override fun expectOAuthCallback(stateToken: String, onServerReady: Completable): Single<AuthorizationCode> {
        val publishSubject = PublishSubject.create<AuthorizationCode>()
        val existingSubject = expectedCallbacks.putIfAbsent(stateToken, publishSubject)
        return if (existingSubject != null) {
            Single.error<AuthorizationCode>(
                    IllegalStateException("Already expecting callback for state token '$stateToken'"))
        } else {
            Completable.fromAction { startUpServerIfRequired() }
                    .onErrorResumeNext { error ->
                        Completable.error(
                                IllegalStateException("Failed to start OAuth callback listening HTTP server on port $SERVER_PORT", error))
                    }
                    .andThen(onServerReady)
                    .andThen(publishSubject.toSingle())
                    .doOnSubscribe {
                        cleanupExecutor.schedule({ timeoutExpectingCallback(stateToken) },
                                expectCallbackTimeout.toMillis(), TimeUnit.MILLISECONDS)
                    }
        }
    }

    private fun authorizationDeclined(stateToken: String): Boolean {
        val publishSubject = publishSubjectForCallback(stateToken)
        publishSubject?.onError(OAuthDeclinedException(stateToken))
        return publishSubject != null
    }

    private fun authorizationFailed(stateToken: String, errorMessage: String): Boolean {
        val publishSubject = publishSubjectForCallback(stateToken)
        publishSubject?.onError(OAuthCallbackException("OAuth authorization failed for state token $stateToken: $errorMessage"))
        return publishSubject != null
    }

    private fun authorizationGranted(stateToken: String, code: AuthorizationCode): Boolean {
        val publishSubject = publishSubjectForCallback(stateToken)
        publishSubject?.let {
            log.debug("Received OAuth callback for state token '$stateToken'")
            it.onNext(code)
            it.onCompleted()
        }
        return publishSubject != null
    }

    private fun publishSubjectForCallback(stateToken: String): PublishSubject<AuthorizationCode>? {
        val publishSubject = expectedCallbacks.remove(stateToken)
        if (publishSubject == null) {
            log.info("Received unexpected OAuth callback for state token '$stateToken'")
        }
        return publishSubject
    }

    private fun timeoutExpectingCallback(stateToken: String) {
        expectedCallbacks.remove(stateToken)
                ?.onError(TimeoutExpectingOAuthCallbackException(stateToken, expectCallbackTimeout))
        shutDownServerIfRequired()
    }

    private fun startUpServerIfRequired(): Boolean {
        serverLifecycleLock.withLock {
            if (server.isRunning.not()) {
                log.info("Starting OAuth callback listening HTTP server on port $SERVER_PORT")
                try {
                    server.start()
                } catch (e: RuntimeException) {
                    return false
                }
            }
        }
        return true
    }

    private fun shutDownServerIfRequired() {
        serverLifecycleLock.withLock {
            if (expectedCallbacks.isEmpty()) {
                try {
                    server.stop()
                } catch (e: RuntimeException) {
                    log.error("Failed to stop OAuth callback listening HTTP server", e)
                }
            }
        }
    }

    private fun Request.describe() = "$method $httpURI"

    private fun HttpServletResponse.replyWith(status: Int, template: String) {
        this.contentType = "text/html; charset=utf-8"
        this.status = status
        DefaultOAuthCallbackListener::class.java.classLoader
                .getResourceAsStream("/html/oauth/$template")
                .copyTo(this.outputStream)
    }
}

open class OAuthCallbackException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)

class TimeoutExpectingOAuthCallbackException(stateToken: String, timeout: Duration) :
        OAuthCallbackException("OAuth callback for state token '$stateToken' has not been received within ${timeout.toMillis()} ms")

class OAuthDeclinedException(stateToken: String) : OAuthCallbackException("User declined Bitbucket OAuth authorization for state token '$stateToken'")
