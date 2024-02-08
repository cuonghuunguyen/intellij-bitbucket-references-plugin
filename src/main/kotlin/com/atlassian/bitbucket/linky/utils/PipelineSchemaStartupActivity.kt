package com.atlassian.bitbucket.linky.utils

import com.atlassian.bitbucket.linky.logger
import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.StartupActivity
import com.intellij.openapi.util.io.FileUtil.createTempFile
import com.intellij.util.concurrency.AppExecutorUtil
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.Duration
import java.util.concurrent.TimeUnit
import kotlin.io.path.Path

private val log = logger()
const val SCHEMA_URL = "https://api.bitbucket.org/schemas/pipelines-configuration"
const val LOCAL_SCHEMA_PATH = "src/main/resources/schemas/bitbucket-pipelines.schema.json"
class PipelineSchemaStartupActivity : StartupActivity.Background {

    override fun runActivity(project: Project) {
        AppExecutorUtil.getAppScheduledExecutorService()
            .scheduleWithFixedDelay(
                { fetchAndUpdateSchema() },
                0,
                Duration.ofHours(1).toMinutes(),
                TimeUnit.MINUTES
            )
    }

    fun fetchAndUpdateSchema() {
        try {
            val downloadedSchemaFile = createTempFile(
                File("src/main/resources/schemas"),
                "bitbucket-pipelines-live",
                ".json"
            )
            // attempt to fetch the schema and write into the file
            with(URL(SCHEMA_URL).openConnection() as HttpURLConnection) {
                downloadedSchemaFile.writeText(inputStream.bufferedReader().use { it.readText() })
            }
            // update the file
            if (downloadedSchemaFile.readText() != File(LOCAL_SCHEMA_PATH).readText()) {
                Files.copy(downloadedSchemaFile.toPath(), Path(LOCAL_SCHEMA_PATH), StandardCopyOption.REPLACE_EXISTING)
            }
            // might need better error handling what is the convention here ?
        } catch (e: IOException) {
            log.warn("Failed to update bitbucket-pipelines.schema.json: ${e.message}")
        }
    }
}
