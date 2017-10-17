package com.atlassian.bitbucket.linky.coroutines

import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.application.ModalityState
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer
import kotlinx.coroutines.experimental.CoroutineDispatcher
import kotlinx.coroutines.experimental.Job
import kotlin.coroutines.experimental.AbstractCoroutineContextElement
import kotlin.coroutines.experimental.CoroutineContext

/**
 * Copied over [org.jetbrains.kotlin.idea.core.util.EDT] from Kotlin `idea/idea-core` module
 *
 * See https://github.com/JetBrains/kotlin/blob/master/idea/idea-core/src/org/jetbrains/kotlin/idea/core/util/CoroutineUtils.kt
 */
public object EDT : CoroutineDispatcher() {
    override fun isDispatchNeeded(context: CoroutineContext): Boolean {
        return !ApplicationManager.getApplication().isDispatchThread
    }

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        val modalityState = context[ModalityStateElement]?.modalityState ?: ModalityState.defaultModalityState()
        ApplicationManager.getApplication().invokeLater(block, modalityState)
    }

    class ModalityStateElement(val modalityState: ModalityState) : AbstractCoroutineContextElement(Key) {
        companion object Key : CoroutineContext.Key<ModalityStateElement>
    }

    operator fun invoke(project: Project) = this + project.cancelOnDisposal
}

// job that is cancelled when the project is disposed
val Project.cancelOnDisposal: Job
    get() = service<ProjectJob>().sharedJob

internal class ProjectJob(project: Project) {
    internal val sharedJob: Job = Job()

    init {
        Disposer.register(project, Disposable {
            sharedJob.cancel()
        })
    }
}
