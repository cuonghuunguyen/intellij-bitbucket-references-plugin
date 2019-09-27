package com.atlassian.bitbucket.linky.util

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import com.atlassian.bitbucket.linky.LinesSelection
import com.atlassian.bitbucket.linky.util.LineSelections.collectLinesSelections
import org.junit.jupiter.api.Test
import java.util.*

internal class LineSelectionsTest {

    @Test
    fun `test empty selections list`() {
        assertThat(collectWithDefaultDelimiters(emptyList()).isPresent).isFalse()
    }

    @Test
    fun `test merge adjacent intervals`() {
        assertThat(
                collectWithDefaultDelimiters(
                        listOf(
                                LinesSelection.of(1, 2),
                                LinesSelection.of(2, 3))
                )
        ).isEqualTo(Optional.of("1:3"))

        assertThat(
                collectWithDefaultDelimiters(
                        listOf(
                                LinesSelection.of(1, 1),
                                LinesSelection.of(2, 2),
                                LinesSelection.of(4, 4))
                )
        ).isEqualTo(Optional.of("1:2,4"))
    }

    @Test
    fun `test merge overlapping intervals`() {
        assertThat(
                collectWithDefaultDelimiters(
                        listOf(
                                LinesSelection.of(1, 3),
                                LinesSelection.of(2, 4))
                )
        ).isEqualTo(Optional.of("1:4"))

        assertThat(
                collectWithDefaultDelimiters(
                        listOf(
                                LinesSelection.of(1, 6),
                                LinesSelection.of(3, 8),
                                LinesSelection.of(2, 4),
                                LinesSelection.of(4, 4))
                )
        ).isEqualTo(Optional.of("1:8"))
    }

    @Test
    fun `test no duplicate intervals in URL`() {
        assertThat(
                collectWithDefaultDelimiters(
                        listOf(
                                LinesSelection.of(14, 16),
                                LinesSelection.of(19, 23),
                                LinesSelection.of(19, 20),
                                LinesSelection.of(21, 23),
                                LinesSelection.of(19, 23),
                                LinesSelection.of(25, 25),
                                LinesSelection.of(25, 25),
                                LinesSelection.of(27, 31))
                )
        ).isEqualTo(Optional.of("14:16,19:23,25,27:31"))
    }

    @Test
    fun `test order intervals`() {
        assertThat(
                collectWithDefaultDelimiters(
                        listOf(
                                LinesSelection.of(12, 14),
                                LinesSelection.of(1, 2),
                                LinesSelection.of(22, 34),
                                LinesSelection.of(10, 10))
                )
        ).isEqualTo(Optional.of("1:2,10,12:14,22:34"))
    }

    @Test
    fun `test prefix`() {
        val prefix = "PREFIX = ["
        val selectionsDelimiter = "];["
        val intervalSign = ""
        val suffix = "]"
        assertThat(
                collectLinesSelections(
                        listOf(
                                LinesSelection.of(1, 2),
                                LinesSelection.of(5, 5),
                                LinesSelection.of(8, 9)),
                        prefix,
                        selectionsDelimiter,
                        intervalSign,
                        suffix)
        ).isEqualTo(Optional.of("${prefix}1${intervalSign}2${selectionsDelimiter}5${selectionsDelimiter}8${intervalSign}9$suffix"))
    }

    private fun collectWithDefaultDelimiters(linesSelections: List<LinesSelection>) =
            collectLinesSelections(linesSelections, "", ",", ":", "")

}
