package com.atlassian.bitbucket.linky

import com.atlassian.bitbucket.linky.blame.BlameLineService
import com.atlassian.bitbucket.linky.discovery.BitbucketRepositoriesService
import com.atlassian.bitbucket.linky.repository.BitbucketRepositorySettings
import com.intellij.dvcs.repo.Repository

interface BitbucketLinkyProvider {
    fun getBitbucketLinky(repository: Repository): BitbucketLinky?
}

class DefaultBitbucketLinkyProvider(private val bitbucketRepositoriesService: BitbucketRepositoriesService,
                                    private val bitbucketRepositorySettings: BitbucketRepositorySettings,
                                    private val blameLineService: BlameLineService) : BitbucketLinkyProvider {

    override fun getBitbucketLinky(repository: Repository): BitbucketLinky? {
        return bitbucketRepositoriesService.getBitbucketRepository(repository)?.let {
            val blameLineReferenceProvider = blameLineService.getBlameLineReferenceProvider(it)
            when (it) {
                is BitbucketRepository.Cloud -> CloudLinky(it, bitbucketRepositorySettings, blameLineReferenceProvider)
                is BitbucketRepository.Server -> ServerLinky(it, bitbucketRepositorySettings, blameLineReferenceProvider)
            }
        }
    }
}
