package com.atlassian.bitbucket.linky

import assertk.assertThat
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import org.junit.jupiter.api.Test

internal class PipelinesFileNameMatcherTest {
    private val pipelinesFileNameMatcher = PipelinesFileNameMatcher()

    @Test
    fun `WHEN checking correct bitbucket-pipelines yml file name THEN return true indicating it is accepted`() {
        assertThat(pipelinesFileNameMatcher.accept("bitbucket-pipelines.yml")).isTrue()
    }

    @Test
    fun `WHEN checking incorrect bitbucket-pipelines yml file name THEN return false indicating it is not accepted`() {
        assertThat(pipelinesFileNameMatcher.accept("random.yml")).isFalse()
    }
}