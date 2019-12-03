package com.atlassian.bitbucket.rest.cloud.config

import com.atlassian.bitbucket.rest.auth.OAuthConsumer
import com.atlassian.bitbucket.rest.cloud.BitbucketCloud
import com.atlassian.bitbucket.rest.cloud.BitbucketCloud.Production
import com.atlassian.bitbucket.rest.cloud.BitbucketCloud.Staging
import com.google.gson.FieldNamingPolicy
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import java.net.URI

val BitbucketCloud.oAuthConsumer: OAuthConsumer
    get() = when (this) {
        is Production -> OAuthConsumer("WuCc3RmCsHYjWNfFzC", "S6DKhcxYHzPvNTuUkySnJUy7aCDNcW3y")
        is Staging -> OAuthConsumer("BEjqbADGxN7eYQHSVA", "c75QVcfGYduPnnp4tzyjJtXPrAubcSwW")
    }

fun BitbucketCloud.oAuthAuthorizationUrl(stateToken: String): URI =
    baseUrl.resolve("/site/oauth2/authorize?client_id=${oAuthConsumer.id}&response_type=code&state=$stateToken")

fun defaultGson(): Gson = GsonBuilder()
    .setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES)
    .create()
