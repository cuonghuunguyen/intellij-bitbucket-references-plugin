package com.atlassian.bitbucket.linky.rest.cloud

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.github.tomakehurst.wiremock.WireMockServer
import com.github.tomakehurst.wiremock.client.WireMock.equalTo
import com.github.tomakehurst.wiremock.client.WireMock.get
import com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.okJson
import com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import java.util.UUID

@ExtendWith(BitbucketCloudMockExtension::class)
class RepositoryApiImplTest {
    @Test
    fun `repository is deserialized correctly`(server: WireMockServer) {
        val repositoryId = RepositoryId.WorkspaceAndSlug("foo", "bar")
        val expectedPath = "/2.0/repositories/foo/bar"

        server.stubFor(
            get(urlPathEqualTo(expectedPath))
                .willReturn(okJson(readResourceFile("repository.json")))
        )

        val repository = BitbucketCloudApiImpl()
            .repository(repositoryId)
            .fetch()
            .get()

        server.verify(
            getRequestedFor(urlPathEqualTo(expectedPath))
                .withQueryParam("fields", equalTo("uuid,name,slug,workspace.uuid,workspace.name,workspace.slug"))
        )

        assertThat(repository).isEqualTo(
            Repository(
                UUID.fromString("13682f34-651b-4206-99b2-f1dc8cb0e9a2"),
                "intellij-bitbucket-references-plugin",
                "intellij-bitbucket-references-plugin",
                Workspace(
                    UUID.fromString("6f461d1e-a3dd-433b-a0e3-7a69daf6ea47"),
                    "Atlassian Labs",
                    "atlassianlabs",
                ),
            )
        )
    }
}
