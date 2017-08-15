package com.atlassian.bitbucket.linky

import com.atlassian.bitbucket.linky.Constants.LOGGER_NAME
import com.intellij.openapi.diagnostic.Logger

fun logger(): Logger = Logger.getInstance(LOGGER_NAME)
