package com.atlassian.bitbucket.linky.actions

import com.atlassian.bitbucket.cloud.rest.BitbucketCloudAddOn
import com.atlassian.bitbucket.linky.logger
import com.intellij.dvcs.push.ui.VcsPushDialog
import com.intellij.dvcs.repo.Repository
import com.intellij.ide.BrowserUtil
import com.intellij.notification.*
import com.intellij.openapi.project.Project
import com.intellij.openapi.vcs.changes.ui.ChangesViewContentManager
import com.intellij.openapi.wm.ToolWindowManager
import com.intellij.vcs.log.impl.VcsLogContentProvider
import icons.BitbucketLinkyIcons
import java.net.URI
import javax.swing.event.HyperlinkEvent


private val log = logger()

private val ACTIONS_NOTIFICATION_GROUP = NotificationGroup("Bitbucket Linky", NotificationDisplayType.STICKY_BALLOON, true)

fun showRevisionNotPushedError(project: Project, repository: Repository) {
    ACTIONS_NOTIFICATION_GROUP.createNotification(
            "Bitbucket Linky: link to a local commit",
            "<p>You created a link for a commit that exists only in your local repository and has not been pushed to the remote repository.</p>" +
                    "<p>You'll get <b>404 Not Found</b> error when you open this link in the browser.</p>" +
                    "<p><br></p>" +
                    "<a href=\"#push\">Push changes to the remote repository</a>" +
                    "<br>" +
                    "<a href=\"#vcslog\">Create a link for another commit in the VCS log</a>",
            NotificationType.WARNING,
            object : NotificationListener.Adapter() {
                override fun hyperlinkActivated(notification: Notification, event: HyperlinkEvent) {
                    when (event.description) {
                        "#push" -> VcsPushDialog(project, listOf(repository), repository).show()
                        "#vcslog" -> {
                            val window = ToolWindowManager.getInstance(project).getToolWindow(ChangesViewContentManager.TOOLWINDOW_ID)
                            val contentManager = window.contentManager
                            for (content in contentManager.contents) {
                                if (VcsLogContentProvider.TAB_NAME == content.displayName) {
                                    contentManager.setSelectedContent(content)
                                    break
                                }
                            }
                            if (!window.isVisible) {
                                window.activate(null, true);
                            }
                        }
                    }
                }
            })
            .setIcon(BitbucketLinkyIcons.Bitbucket)
            .setImportant(true)
            .notify(project)
}

fun showBitbucketCloudAddOnRequiredError(project: Project,
                                         action: String,
                                         addOn: BitbucketCloudAddOn,
                                         installViewUrl: URI) {
    ACTIONS_NOTIFICATION_GROUP.createNotification(
            "Bitbucket Linky: related pull requests",
            "<p>\"${addOn.name}\" add-on for Bitbucket Cloud is required to $action in this repository.</p>" +
                    "<p><br></p>" +
                    "<p><a href=\"#navigateToAddOnInfoPage\">Show on Atlassian Marketplace</a></p>" +
                    "<p><a href=\"#navigateToInstallPage\">Install to Bitbucket Cloud</a></p>",
            NotificationType.ERROR,
            object : NotificationListener.Adapter() {
                override fun hyperlinkActivated(notification: Notification, event: HyperlinkEvent) {
                    when (event.description) {
                        "#navigateToAddOnInfoPage" -> BrowserUtil.browse(addOn.url)
                        "#navigateToInstallPage" -> BrowserUtil.browse(installViewUrl)
                    }
                }
            })
            .setIcon(BitbucketLinkyIcons.Bitbucket)
            .setImportant(true)
            .notify(project)
}
