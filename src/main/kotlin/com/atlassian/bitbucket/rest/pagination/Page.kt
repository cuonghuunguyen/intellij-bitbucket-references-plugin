package com.atlassian.bitbucket.rest.pagination

import com.atlassian.bitbucket.rest.cloud.BitbucketCloudApi
import java.util.concurrent.CompletableFuture

data class Page<T>(
    val items: List<T>,
    val pageSize: Int,
    val pageNumber: Int? = null,
    val totalSize: Int? = null,
    val nextPage: ((BitbucketCloudApi) -> CompletableFuture<Page<T>>)?,
    val previousPage: ((BitbucketCloudApi) -> CompletableFuture<Page<T>>)?
)
