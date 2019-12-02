package com.atlassian.bitbucket.linky.rest

private const val SERVICE_NAME_PREFIX = "IntelliJ Platform"

internal fun generateServiceName(key: String): String = "$SERVICE_NAME_PREFIX Linky — $key"
