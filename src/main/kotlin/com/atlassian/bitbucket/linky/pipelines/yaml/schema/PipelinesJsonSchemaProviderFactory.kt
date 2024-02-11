package com.atlassian.bitbucket.linky.pipelines.yaml.schema

import com.atlassian.bitbucket.linky.pipelines.yaml.BitbucketPipelinesYamlFileType
import com.intellij.openapi.application.PathManager.getConfigDir
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VfsUtil
import com.intellij.openapi.vfs.VirtualFile
import com.jetbrains.jsonSchema.extension.JsonSchemaFileProvider
import com.jetbrains.jsonSchema.extension.JsonSchemaProviderFactory
import com.jetbrains.jsonSchema.extension.SchemaType
import kotlin.io.path.exists

class PipelinesJsonSchemaProviderFactory : JsonSchemaProviderFactory {
    override fun getProviders(project: Project) = listOf(PipelinesJsonSchemaProvider)
}

object PipelinesJsonSchemaProvider : JsonSchemaFileProvider {

    override fun getName() = "Bitbucket Pipelines configuration"

    override fun isAvailable(file: VirtualFile) =
        file.fileType == BitbucketPipelinesYamlFileType

    override fun getSchemaFile(): VirtualFile? {
        val schemaName = if (service<PipelinesPreferences>().useInternalJsonSchema()) {
            "bitbucket-pipelines.schema.json"
        } else {
            "bitbucket-pipelines-internal.schema.json"
        }

        val localSchemaPath = getConfigDir().resolve("schemas").resolve(schemaName)

        return if (localSchemaPath.exists()) {
            VfsUtil.findFile(localSchemaPath, true)
        } else {
            val resourcePath = "/schemas/$schemaName"
            val resource = javaClass.getResource(resourcePath) ?: throw IllegalStateException("No schema found at $resourcePath")
            VfsUtil.findFileByURL(resource)
        }
    }

    override fun getSchemaType() = SchemaType.embeddedSchema
}
