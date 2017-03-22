package com.atlassian.bitbucket.linky

import com.atlassian.bitbucket.linky.discovery.BitbucketRepositoriesService
import com.atlassian.bitbucket.linky.repository.BitbucketRepositorySettings

interface BitbucketLinkyProvider {
    fun getBitbucketLinky(linkyFile: LinkyFile): BitbucketLinky?
}

class DefaultBitbucketLinkyProvider(private val bitbucketRepositoriesService: BitbucketRepositoriesService,
                                    private val bitbucketRepositorySettings: BitbucketRepositorySettings) : BitbucketLinkyProvider {

    override fun getBitbucketLinky(linkyFile: LinkyFile): BitbucketLinky? {
        return bitbucketRepositoriesService.getBitbucketRepository(linkyFile.repository)?.let {
            when (it) {
                is BitbucketRepository.Cloud -> CloudLinky(it, bitbucketRepositorySettings)
                is BitbucketRepository.Server -> ServerLinky(it, bitbucketRepositorySettings)
            }
        }
    }
}
