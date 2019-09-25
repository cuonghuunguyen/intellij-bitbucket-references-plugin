package com.atlassian.bitbucket.linky

import com.atlassian.bitbucket.linky.icons.BitbucketLinkyIcons
import com.intellij.lang.Language
import com.intellij.openapi.fileTypes.FileNameMatcher
import com.intellij.openapi.fileTypes.FileTypeConsumer
import com.intellij.openapi.fileTypes.FileTypeFactory
import com.intellij.openapi.fileTypes.LanguageFileType
import javax.swing.Icon

class PipelinesLanguage : Language("Pipelines")

class PipelinesFileType private constructor() : LanguageFileType(PipelinesLanguage()) {
    companion object {
        val INSTANCE = PipelinesFileType()
    }

    override fun getIcon(): Icon? = BitbucketLinkyIcons.Bitbucket
    override fun getName(): String = "Bitbucket pipelines yaml file"
    override fun getDefaultExtension(): String = "yml"
    override fun getDescription(): String = "Bitbucket pipelines yaml file"
}

class PipelinesFileTypeFactory : FileTypeFactory() {
    override fun createFileTypes(consumer: FileTypeConsumer) = consumer.consume(PipelinesFileType.INSTANCE, PipelinesFileNameMatcher())
}

class PipelinesFileNameMatcher() : FileNameMatcher {
    override fun getPresentableString(): String = "Pipelines Name Matcher"
    override fun accept(fileName: String): Boolean = fileName == "bitbucket-pipelines.yml"
}