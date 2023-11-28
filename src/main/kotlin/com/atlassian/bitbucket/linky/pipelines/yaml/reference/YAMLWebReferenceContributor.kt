package com.atlassian.bitbucket.linky.pipelines.yaml.reference

import com.atlassian.bitbucket.linky.pipelines.yaml.pattern.inPipelinesFilePattern
import com.atlassian.bitbucket.linky.pipelines.yaml.pattern.yamlKeyValuePattern
import com.atlassian.bitbucket.linky.rest.cloud.BitbucketCloud
import com.intellij.openapi.paths.GlobalPathReferenceProvider
import com.intellij.openapi.paths.WebReference
import com.intellij.patterns.ElementPattern
import com.intellij.patterns.PlatformPatterns.psiElement
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiReference
import com.intellij.psi.PsiReferenceContributor
import com.intellij.psi.PsiReferenceProvider
import com.intellij.psi.PsiReferenceRegistrar
import com.intellij.util.ProcessingContext
import org.apache.http.client.utils.URIBuilder
import org.jetbrains.yaml.psi.YAMLScalar

class YAMLWebReferenceContributor : PsiReferenceContributor() {

    override fun registerReferenceProviders(registrar: PsiReferenceRegistrar) {
        registrar.registerReferenceProvider(
            definitionUsageInStepPattern("import"),
            YAMLWebReferenceProvider()
        )
    }

    private fun definitionUsageInStepPattern(type: String): ElementPattern<YAMLScalar> =
        psiElement(YAMLScalar::class.java)
            .and(inPipelinesFilePattern)
            .withParent(yamlKeyValuePattern(type))
}

private class YAMLWebReferenceProvider() : PsiReferenceProvider() {
    override fun getReferencesByElement(element: PsiElement, context: ProcessingContext): Array<PsiReference> {
        if (element !is YAMLScalar) return PsiReference.EMPTY_ARRAY
        if (!element.textContains(':')) return PsiReference.EMPTY_ARRAY
        val escaper = element.createLiteralTextEscaper()
        if (!escaper.isOneLine) return PsiReference.EMPTY_ARRAY
        var textRange = escaper.relevantTextRange

        if (textRange.isEmpty) return PsiReference.EMPTY_ARRAY
        var urlValue = getURL(element)
        return if (GlobalPathReferenceProvider.isWebReferenceUrl(urlValue)) {
            arrayOf<PsiReference>(WebReference(element, textRange, urlValue))
        } else { PsiReference.EMPTY_ARRAY }
    }

    private fun getURL(element: YAMLScalar): String {
        val text = element.text
        if (text.contains(":")) {
            val parts = text.split(":")
            if (parts.size == 3) {
                val (repo, branch, tag) = parts
                val url = URIBuilder(BitbucketCloud.baseUrl)
                    .setPathSegments("bitbucketci", repo, "src", branch, "bitbucket-pipelines.yml")
                    .setFragment(tag)
                    .build()
                return url.toString()
            }
        }
        return element.textValue
    }
}
