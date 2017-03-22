package com.atlassian.bitbucket.linky.actions.link

import com.atlassian.bitbucket.linky.action.ActionUtil
import com.atlassian.bitbucket.linky.actions.LinkyFileActionContext
import com.atlassian.bitbucket.linky.actions.linkyActionContext
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.project.DumbAwareAction

class BitbucketCreatePullRequestAction : DumbAwareAction() {

    override fun actionPerformed(event: AnActionEvent) {
        val ctx = event.linkyActionContext()
        if (ctx is LinkyFileActionContext) {
            ctx.getLinky()
                    ?.getPullRequestUri()
                    ?.ifPresent { ActionUtil.openUriInBrowser(ctx.project, it) }
        }
    }

    override fun update(event: AnActionEvent) {
        val actionContext = event.linkyActionContext()
        if (actionContext is LinkyFileActionContext) {
            val linky = actionContext.getLinky()
            if (linky != null) {
                event.presentation.isVisible = true
                if (linky.getPullRequestUri().isPresent) {
                    event.presentation.isEnabled = true
                } else {
                    event.presentation.isEnabled = false
                    event.presentation.description = "You should be on a branch to create a Pull Request"
                }
            } else {
                event.presentation.isEnabledAndVisible = false
            }
        } else {
            event.presentation.isEnabledAndVisible = false
        }
    }
}
