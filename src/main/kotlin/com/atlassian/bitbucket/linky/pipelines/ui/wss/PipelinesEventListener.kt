package com.atlassian.bitbucket.linky.pipelines.ui.wss

import com.atlassian.bitbucket.linky.rest.cloud.Pipeline
import com.atlassian.bitbucket.linky.rest.cloud.RepositoryId
import com.intellij.util.messages.Topic

interface PipelinesEventListener {
    companion object {
        val topic = Topic.create(
            "BitbucketPipelines.Event",
            PipelinesEventListener::class.java,
        )
    }

    fun pipelineUpdated(repository: RepositoryId.Uuids, pipeline: Pipeline)
}
