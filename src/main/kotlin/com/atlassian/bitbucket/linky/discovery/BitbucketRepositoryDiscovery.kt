package com.atlassian.bitbucket.linky.discovery

import com.atlassian.bitbucket.linky.repository.traverseRepositories
import com.intellij.openapi.project.Project

fun Project.discoverRepositories() = traverseRepositories().forEach { RepositoryAnalyzer.analyzeRepository(it) }
