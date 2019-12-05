package com.atlassian.bitbucket.linky.pipelines.yaml.vcs

import com.intellij.dvcs.repo.VcsRepositoryManager
import com.intellij.openapi.components.service
import com.intellij.psi.PsiFile

fun repositoryForFile(file: PsiFile) =
    file.project.service<VcsRepositoryManager>().getRepositoryForFile(file.virtualFile)
