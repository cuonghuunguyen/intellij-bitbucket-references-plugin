package com.atlassian.bitbucket.linky.pipelines.ui

import com.atlassian.bitbucket.linky.rest.cloud.Pipeline
import com.intellij.openapi.actionSystem.DataKey

object PipelinesActionKeys {

    val SELECTED_PIPELINE = DataKey.create<Pipeline>("com.atlassian.bitbucket.linky.pipelines.list.selected")
}
