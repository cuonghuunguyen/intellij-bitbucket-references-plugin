package com.atlassian.bitbucket.linky.actions.prlinks

import com.atlassian.bitbucket.cloud.rest.BitbucketCloudAddOn
import com.atlassian.bitbucket.cloud.rest.pullrequest.PullRequest
import com.atlassian.bitbucket.linky.Constants
import com.atlassian.bitbucket.linky.actions.showLogInFileManager
import com.atlassian.bitbucket.linky.logger
import com.intellij.ide.BrowserUtil
import com.intellij.openapi.ui.PanelWithActionsAndCloseButton
import com.intellij.ui.JBSplitter
import com.intellij.ui.SimpleTextAttributes
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.content.ContentManager
import com.intellij.ui.table.JBTable
import java.awt.BorderLayout
import java.net.URI
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import javax.swing.JPanel
import javax.swing.table.AbstractTableModel

private val log = logger()

class CommitPullRequestsPanel(contentManager: ContentManager?) :
        PanelWithActionsAndCloseButton(contentManager, null) {

    private val prTable = JBTable(PullRequestTableModel(listOf())).apply {
        showVerticalLines = false
    }
    private val prTablePanel = JPanel(BorderLayout()).apply { add(JBScrollPane(prTable), BorderLayout.CENTER) }

    private val prDetailsPanel = JPanel(BorderLayout())
    private val tableDetailsSplitter =
            JBSplitter("bitbucketlinky.prlinks.toolwindow.splitter", 0.8f)
                    .apply {
                        firstComponent = prTablePanel
                        secondComponent = prDetailsPanel
                    }

    private val mainPanel = JPanel(BorderLayout()).apply { add(tableDetailsSplitter, BorderLayout.CENTER) }

    init {
        init()
    }

    override fun createCenterPanel() = mainPanel
    override fun dispose() = Unit

    fun showLoading() {
        prTable.apply {
            emptyText.clear().appendText("Looking for related Pull Requests...")
        }
    }

    fun showPullRequests(pullRequests: List<PullRequest>) {
        prTable.model = PullRequestTableModel(pullRequests)
    }

    fun showAddOnMissingError(addOn: BitbucketCloudAddOn, installUrl: URI) {
        prTable.emptyText.clear()
                .appendText(addOn.name, SimpleTextAttributes.LINK_ATTRIBUTES) { BrowserUtil.browse(addOn.url) }
                .appendText(" add-on for Bitbucket Cloud is required to find related Pull Requests, click ")
                .appendText("here", SimpleTextAttributes.LINK_ATTRIBUTES) { BrowserUtil.browse(installUrl) }
                .appendText(" to install it now")
    }

    fun showAuthenticationRequiredError() {
        prTable.emptyText.clear()
                .appendText("Authentication required to find related Pull Requests")
    }

    fun showGenericError() {
        prTable.emptyText.clear()
                .appendText("Failed to lookup related Pull Requests, please ")
                .appendText("check the log", SimpleTextAttributes.LINK_ATTRIBUTES) { showLogInFileManager() }
                .appendText(" and ")
                .appendText("raise an issue", SimpleTextAttributes.LINK_ATTRIBUTES) { BrowserUtil.browse(Constants.LINKY_ISSUES_URL) }
    }

    fun showNetworkError() {
        prTable.emptyText.clear()
                .appendText("Bitbucket seems unreachable, check your network connection")
    }

    private class PullRequestTableModel(private val pullRequests: List<PullRequest>) : AbstractTableModel() {
        private val idColumn = 0
        private val titleColumn = 1
        private val authorColumn = 2
        private val createdDateColumn = 3

        override fun getRowCount(): Int = pullRequests.size

        override fun getColumnCount(): Int = 4

        override fun getColumnName(columnIndex: Int): String {
            return when (columnIndex) {
                idColumn -> "ID"
                titleColumn -> "Title"
                authorColumn -> "Author"
                createdDateColumn -> "Created"
                else -> "".also { log.error("Unexpected column index '$columnIndex' in the pull requests table") }
            }
        }

        override fun getValueAt(rowIndex: Int, columnIndex: Int): Any {
            val pullRequest = pullRequests[rowIndex]
            return when (columnIndex) {
                idColumn -> "<html><a href=\"${pullRequest.links["html"]?.href}\">${pullRequest.id}</a></html>"
                titleColumn -> pullRequest.title
                authorColumn -> pullRequest.author.name
                createdDateColumn -> pullRequest.createdDate.displayValue()
                else -> "".also { log.error("Unexpected column index '$columnIndex' in the pull requests table") }
            }
        }

        private fun OffsetDateTime.displayValue() =
                toLocalDateTime()
                        .format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                        .replace('T', ' ')
    }
}
