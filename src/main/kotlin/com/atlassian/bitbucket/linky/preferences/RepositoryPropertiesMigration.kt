package com.atlassian.bitbucket.linky.preferences

import com.atlassian.bitbucket.linky.repository.ProjectRepositoriesTraverser
import com.intellij.dvcs.repo.Repository
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.StartupActivity

class RepositoryPropertiesMigration : StartupActivity {

    override fun runActivity(project: Project) {
        val legacyProperties = project.service<RepositoryPreferencesState>().properties
        if (legacyProperties.isEmpty()) {
            return
        }

        val repositories = project.service<ProjectRepositoriesTraverser>().traverseRepositories()
        legacyProperties.forEach { (keyPair, value) ->
            val (repoRelativePath, key) = keyPair

            fun Repository.migrateProperty() {
                preferences().setProperty(key.replace('_', '-'), value)
            }

            if (repoRelativePath == "/") {
                if (repositories.size == 1) {
                    repositories.first().migrateProperty()
                }
            } else {
                repositories.firstOrNull { it.root.path.endsWith(repoRelativePath) }?.migrateProperty()
            }
        }
        legacyProperties.clear()
    }
}
