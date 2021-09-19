package com.atlassian.bitbucket.linky.rest.cloud

import com.atlassian.bitbucket.linky.rest.cloud.RepositoryId.WorkspaceAndSlug
import org.apache.commons.lang3.RandomStringUtils.randomAlphanumeric

fun uniqueRepositoryId() = WorkspaceAndSlug(randomAlphanumeric(5, 10), randomAlphanumeric(5, 10))

fun readResourceFile(fileName: String) =
    object {}.javaClass.getResource(fileName)?.readText()
        ?: throw IllegalArgumentException("No resource file found '$fileName'")
