package com.atlassian.bitbucket.linky.rest.cloud

import java.util.UUID

internal fun parseBitbucketUuid(uuid: String): UUID = UUID.fromString(uuid.trim('{', '}'))

internal fun UUID.toBitbucketUuid(): String = "{${toString()}}"
