package com.atlassian.bitbucket.linky.actions

import com.atlassian.bitbucket.linky.LinkyBundle.message
import com.atlassian.bitbucket.linky.icons.BitbucketLinkyIcons
import com.intellij.dvcs.push.ui.VcsPushDialog
import com.intellij.dvcs.repo.Repository
import com.intellij.notification.Notification
import com.intellij.notification.NotificationAction
import com.intellij.notification.NotificationGroup
import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.NotificationType
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.project.Project

val notificationGroup: NotificationGroup =
    NotificationGroupManager.getInstance().getNotificationGroup("linky.balloon")
val stickyNotificationGroup: NotificationGroup =
    NotificationGroupManager.getInstance().getNotificationGroup("linky.sticky.balloon")

fun showLinkToLocalRevisionError(project: Project, repository: Repository) {
    stickyNotificationGroup.createNotification(
        message("action.commit.link.local.title"),
        message("action.commit.link.local.text"),
        NotificationType.WARNING
    )
        .addAction(object : NotificationAction("Push changes") {
            override fun actionPerformed(e: AnActionEvent, notification: Notification) {
                VcsPushDialog(project, listOf(repository), repository).show()
            }
        })
        .setIcon(BitbucketLinkyIcons.Bitbucket)
        .setImportant(true)
        .notify(project)
}
