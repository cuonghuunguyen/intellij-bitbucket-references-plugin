package com.atlassian.bitbucket.linky.rest.oauth

import com.atlassian.bitbucket.cloud.rest.BitbucketCloudInstance
import com.atlassian.bitbucket.cloud.rest.Production
import com.atlassian.bitbucket.cloud.rest.Staging
import com.atlassian.bitbucket.cloud.rest.oauth.OAuthConsumer
import com.atlassian.bitbucket.linky.rest.NoOAuthConsumerException
import java.net.URI

val BitbucketCloudInstance.oAuthConsumer: BitbucketCloudOAuthConsumer
    get() = when (this) {
        is Production -> BitbucketOrgOAuthConsumer
        is Staging -> StagingBbInfNetOAuthConsumer
        else -> throw NoOAuthConsumerException("No OAuth consumer registered for Bitbucket Cloud ($baseUrl)")
    }

interface BitbucketCloudOAuthConsumer : OAuthConsumer {
    fun authorizationUrl(stateToken: String): URI
}

object BitbucketOrgOAuthConsumer : BitbucketCloudOAuthConsumer {
    override val id: String
        get() = "WuCc3RmCsHYjWNfFzC"
    override val secret: String
        get() = "S6DKhcxYHzPvNTuUkySnJUy7aCDNcW3y"

    override fun authorizationUrl(stateToken: String): URI =
            URI.create("https://bitbucket.org/site/oauth2/authorize?client_id=$id&response_type=code&state=$stateToken")
}

object StagingBbInfNetOAuthConsumer : BitbucketCloudOAuthConsumer {
    override val id: String
        get() = "BEjqbADGxN7eYQHSVA"
    override val secret: String
        get() = "c75QVcfGYduPnnp4tzyjJtXPrAubcSwW"

    override fun authorizationUrl(stateToken: String): URI =
            URI.create("https://staging.bb-inf.net/site/oauth2/authorize?client_id=$id&response_type=code&state=$stateToken")
}
