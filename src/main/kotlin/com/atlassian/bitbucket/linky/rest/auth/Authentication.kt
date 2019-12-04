package com.atlassian.bitbucket.linky.rest.auth

import com.atlassian.bitbucket.linky.rest.auth.OAuthTokens.RefreshAndAccessTokens


sealed class Authentication {
    object Guest : Authentication()
    data class Basic(val username: String, val password: String) : Authentication()
    data class AccessToken(val token: PersonalAccessToken) : Authentication()
    data class OAuth(
        val consumer: OAuthConsumer,
        val tokens: OAuthTokens,
        val onTokensUpdate: (RefreshAndAccessTokens) -> Unit = { }
    ) : Authentication()
}
