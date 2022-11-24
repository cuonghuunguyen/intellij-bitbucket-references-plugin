package com.atlassian.bitbucket.linky.configuration

import com.atlassian.bitbucket.linky.LinkyBundle.message
import com.atlassian.bitbucket.linky.discovery.BitbucketRepositoriesService
import com.atlassian.bitbucket.linky.discovery.matchesCloudPattern
import com.atlassian.bitbucket.linky.discovery.matchesServerPattern
import com.atlassian.bitbucket.linky.repository.getRemoteUrls
import com.atlassian.bitbucket.linky.repository.traverseRepositories
import com.intellij.openapi.components.service
import com.intellij.openapi.options.Configurable
import com.intellij.openapi.options.SearchableConfigurable
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.MasterDetailsComponent
import com.intellij.openapi.ui.MasterDetailsStateService
import com.intellij.util.ui.tree.TreeUtil
import java.awt.Dimension

class RepositoriesConfigurable(
    private val project: Project,
) : MasterDetailsComponent(), SearchableConfigurable, Configurable.NoScroll {
    private val linkedReposParentNode =
        MyNode(RepoGroupConfigurableItem(message("preferences.repositories.tree.node.linked.title")), true)
    private val linkableReposNode =
        MyNode(RepoGroupConfigurableItem(message("preferences.repositories.tree.node.linkable.title")), true)
    private val unsupportedReposNode =
        MyNode(RepoGroupConfigurableItem(message("preferences.repositories.tree.node.unsupported.title")), true)

    init {
        initTree()
    }

    override fun getId(): String = "com.atlassian.bitbucket.linky.repositories"

    override fun getDisplayName(): String = message("preferences.repositories.title")

    override fun initTree() {
        super.initTree()

        val emptyText = myTree.emptyText
        emptyText.text = message("preferences.repositories.tree.empty.text")
    }

    override fun getEmptySelectionString(): String = message("preferences.repositories.tree.empty.selection.text")

    override fun getStateService(): MasterDetailsStateService =
        MasterDetailsStateService.getInstance(project)

    override fun getComponentStateKey(): String = "BitbucketLinky.Repositories.UI"

    override fun reset() {
        // TODO preserve selection
        reloadRepositories()
        super<MasterDetailsComponent>.reset()

        master.minimumSize = Dimension(200, master.minimumSize.height)
        TreeUtil.expandAll(myTree)
    }

    private fun reloadRepositories() {
        val bbRepoService = project.service<BitbucketRepositoriesService>()
        val allRepos = project.traverseRepositories().sortedBy { it.root.name }

        val linkedRepos = allRepos.filter { bbRepoService.getBitbucketRepositories(it).isNotEmpty() }
        val linkableRepos = allRepos
            .filterNot { it in linkedRepos }
            .filter { it.getRemoteUrls().any { url -> url.matchesCloudPattern() || url.matchesServerPattern() } }
        val unsupportedRepos = allRepos
            .filterNot { it in linkedRepos }
            .filterNot { it in linkableRepos }

        arrayOf(myRoot, linkedReposParentNode, linkableReposNode, unsupportedReposNode)
            .forEach { it.removeAllChildren() }

        if (linkedRepos.isNotEmpty()) {
            addNode(linkedReposParentNode, myRoot)
            linkedRepos.forEach {
                addNode(MyNode(LinkedRepoConfigurableItem(it)), linkedReposParentNode)
            }
        }
        if (linkableRepos.isNotEmpty()) {
            addNode(linkableReposNode, myRoot)
            // TODO add linkable repos
        }
        if (unsupportedRepos.isNotEmpty()) {
            addNode(unsupportedReposNode, myRoot)
            unsupportedRepos.forEach {
                addNode(MyNode(UnsupportedRepoConfigurableItem(it)), unsupportedReposNode)
            }
        }
    }
}
