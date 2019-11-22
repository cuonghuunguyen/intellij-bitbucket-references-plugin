package com.atlassian.bitbucket.linky.repository

import com.atlassian.bitbucket.linky.Revision
import com.atlassian.bitbucket.linky.discovery.RemoteUrl
import com.intellij.dvcs.repo.Repository
import com.intellij.openapi.project.Project
import com.intellij.openapi.vcs.AbstractVcs
import com.intellij.openapi.vfs.VfsUtil
import git4idea.repo.GitRepository
import org.apache.commons.lang.StringUtils
import org.zmlx.hg4idea.repo.HgRepository

class ProjectRepositoriesTraverser(private val project: Project) {
    fun traverseRepositories(): Collection<Repository> =
            RepositoriesTraverser.EP_NAME.extensions
                    .map { it.traverseRepositories(project) }
                    .flatten()
}

fun AbstractVcs<*>.isGit() = this.keyInstanceMethod.name == "Git"
fun AbstractVcs<*>.isHg() = this.keyInstanceMethod.name == "hg4idea"

fun Repository.isGit() = this.vcs.isGit()
fun Repository.isHg() = this.vcs.isHg()

fun Repository.getCurrentRemoteUrl(): RemoteUrl? =
        if (isGit() && this is GitRepository) {
            getCurrentRemoteUrl()
        } else if (isHg() && this is HgRepository) {
            getCurrentRemoteUrl()
        } else null

fun Repository.getRemoteUrls(): List<RemoteUrl> =
        if (isGit() && this is GitRepository) {
            getRemoteUrls()
        } else if (isHg() && this is HgRepository) {
            getRemoteUrls()
        } else {
            emptyList()
        }

fun Repository.getOrderedRemoteUrls(): List<RemoteUrl> =
        getCurrentRemoteUrl()
                ?.let { current -> listOf(current) + getRemoteUrls().filterNot { it == current } }
                ?: getRemoteUrls()

fun Repository.getRelativePathInProject(): String =
        StringUtils.defaultIfEmpty(VfsUtil.getRelativePath(root, project.baseDir), "/")

fun Repository.hasRevisionBeenPushed(revision: Revision): Boolean =
// if push status is unknown, assume the happy case
        when {
            this.isGit() && this is GitRepository -> hasRevisionBeenPushed(revision)
            this.isHg() && this is HgRepository -> hasRevisionBeenPushed(revision)
            else -> true
        }
