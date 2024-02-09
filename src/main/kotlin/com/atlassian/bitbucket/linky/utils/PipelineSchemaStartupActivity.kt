package com.atlassian.bitbucket.linky.utils

import com.atlassian.bitbucket.linky.logger
import com.intellij.openapi.application.PathManager.getConfigDir
import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.ProjectActivity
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

private val log = logger()
const val SCHEMA_URL = "https://api.bitbucket.org/schemas/pipelines-configuration"
const val SCHEMA_FILE_NAME = "bitbucket-pipelines.schema.json"

class PipelineSchemaStartupActivity : ProjectActivity {

    override suspend fun execute(project: Project) {
        createLocalSchemaFile()
        AppExecutorUtil.getAppScheduledExecutorService()
            .scheduleWithFixedDelay(
                { fetchAndUpdateSchema() },
                0,
                Duration.ofDays(1).toMinutes(),
                TimeUnit.MINUTES
            )
    }

    private fun createLocalSchemaFile() {
        try {
            val configDir = getConfigDir().resolve("schemas").toFile()
            if (!configDir.exists()) {
                configDir.mkdir()
            }
            val file = File(configDir, SCHEMA_FILE_NAME)
            if (!file.exists()) {
                file.createNewFile()
            }
        } catch (e: Exception) {
            log.warn("Failed to create bitbucket-pipelines.schema.json locally: ${e.message}")
        }
    }

    private fun fetchAndUpdateSchema() {
        try {
            val localSchemaVersion = getConfigDir().resolve("schemas").resolve(SCHEMA_FILE_NAME).toFile()
            if (!localSchemaVersion.exists()) return

            val downloadedSchemaFile = createTempFile(
                File("src/main/resources/schemas"),
                "bitbucket-pipelines-live",
                ".json"
            )

            with(URL(SCHEMA_URL).openConnection() as HttpURLConnection) {
                downloadedSchemaFile.writeText(inputStream.bufferedReader().use { it.readText() })
            }

            if (Files.mismatch(downloadedSchemaFile.toPath(), localSchemaVersion.toPath()) != -1L) {
                Files.copy(downloadedSchemaFile.toPath(), localSchemaVersion.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
        } catch (e: IOException) {
            log.warn("Failed to update bitbucket-pipelines.schema.json locally: ${e.message}")
        }
    }
}
