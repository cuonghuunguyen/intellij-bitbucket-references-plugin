package com.atlassian.bitbucket.linky.actions

import com.atlassian.bitbucket.linky.BitbucketLinkyProvider
import com.atlassian.bitbucket.linky.Constants.LOGGER_NAME
import com.atlassian.bitbucket.linky.LinkyFile
import com.atlassian.bitbucket.linky.blame.blameLineReferenceProvider
import com.atlassian.bitbucket.linky.revisionHash
import com.google.common.cache.CacheBuilder
import com.google.common.cache.CacheLoader
import com.google.common.cache.LoadingCache
import com.intellij.dvcs.repo.Repository
import com.intellij.dvcs.repo.VcsRepositoryManager
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.actionSystem.DataContext
import com.intellij.openapi.components.ServiceManager
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.io.FileUtil
import com.intellij.openapi.vcs.FilePath
import com.intellij.openapi.vcs.FileStatus
import com.intellij.openapi.vcs.FileStatusManager
import com.intellij.openapi.vcs.ProjectLevelVcsManager
import com.intellij.openapi.vcs.vfs.ContentRevisionVirtualFile
import com.intellij.openapi.vcs.vfs.VcsVirtualFile
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.vcsUtil.VcsUtil
import java.util.concurrent.TimeUnit

private val log = Logger.getInstance(LOGGER_NAME)

sealed class LinkyActionContext

data class LinkyFileActionContext(val linkyFile: LinkyFile) : LinkyActionContext() {
    val project = linkyFile.repository.project
    fun getLinky() = ServiceManager.getService(linkyFile.repository.project, BitbucketLinkyProvider::class.java)
            .getBitbucketLinky(linkyFile.repository)
}

object EmptyLinkyActionContext : LinkyActionContext()

interface LinkyActionContextProvider {
    fun getLinkyActionContext(event: AnActionEvent): LinkyActionContext
}

class CachingLinkyActionContextProvider(val project: Project,
                                        val vcsManager: ProjectLevelVcsManager,
                                        val vcsRepositoryManager: VcsRepositoryManager) : LinkyActionContextProvider {

    private val cache: LoadingCache<DataContext, LinkyActionContext> = CacheBuilder.newBuilder()
            .expireAfterAccess(5, TimeUnit.SECONDS)
            .build(CacheLoader.from { event ->
                event?.let { gatherLinkyActionContext(it) } ?: EmptyLinkyActionContext
            })

    override fun getLinkyActionContext(event: AnActionEvent): LinkyActionContext = cache.get(event.dataContext)

    private fun gatherLinkyActionContext(context: DataContext): LinkyActionContext {
        val file = CommonDataKeys.VIRTUAL_FILE.getData(context) ?:
                return emptyLinkActionContext("no target virtual file")

        val contextProject = CommonDataKeys.PROJECT.getData(context) ?:
                return emptyLinkActionContext("invoked outside of a project")
        if (contextProject != project) {
            return emptyLinkActionContext("expected project '${project.name}, context project is '${contextProject.name}'")
        }

        val filePath: FilePath?
        val repository: Repository?
        val fileRevision: String?
        if (file is VcsVirtualFile) {
            filePath = VcsUtil.getFilePath(file.getPath())
            repository = repositoryForFile(filePath)
            fileRevision = file.fileRevision?.revisionNumber?.revisionHash
        } else if (file is ContentRevisionVirtualFile) {
            filePath = file.contentRevision.file
            repository = repositoryForFile(filePath)
            fileRevision = file.contentRevision.revisionNumber.revisionHash
        } else {
            filePath = VcsUtil.getFilePath(file.path)
            repository = repositoryForFile(filePath)
            fileRevision = repository?.let { it.currentRevision ?: it.currentBranchName }
        }

        if (filePath == null) {
            return emptyLinkActionContext("unrecognized file path")
        }
        if (repository == null) {
            return emptyLinkActionContext("unrecognized VCS repository")
        }
        if (fileRevision == null) {
            return emptyLinkActionContext("unrecognized file revision")
        }
        if (!fileTrackedStatus(project, file)) {
            return emptyLinkActionContext("file is not in tracked status")
        }

        val relativePath = FileUtil.getRelativePath(repository.root.path, filePath.path, '/') ?:
                return emptyLinkActionContext("empty relative path")

        return LinkyFileActionContext(LinkyFile(file, repository, fileRevision, relativePath, repository.blameLineReferenceProvider()))
    }

    private fun fileTrackedStatus(project: Project, file: VirtualFile) =
            FileStatusManager.getInstance(project)?.getStatus(file) !in listOf(FileStatus.UNKNOWN, FileStatus.IGNORED)

    private fun emptyLinkActionContext(description: String) =
            EmptyLinkyActionContext.also {
                log.debug("Linky context is empty: $description")
            }

    private fun repositoryForFile(filePath: FilePath) =
            vcsRepositoryManager.getRepositoryForRoot(vcsManager.getVcsRootFor(filePath))
}

fun AnActionEvent.linkyActionContext() =
        project?.let {
            ServiceManager.getService(it, LinkyActionContextProvider::class.java).getLinkyActionContext(this)
        } ?: EmptyLinkyActionContext
