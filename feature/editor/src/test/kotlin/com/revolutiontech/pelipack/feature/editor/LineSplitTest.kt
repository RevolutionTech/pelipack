package com.revolutiontech.pelipack.feature.editor

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class LineSplitTest {
    @Test
    fun `E11 Enter mid-text moves the rest into a new item below`() {
        assertThat(
            LineSplit.of("Soc\nks"),
        ).isEqualTo(LineSplit("Soc", listOf("ks"), insertAbove = false, isEnter = true))
    }

    @Test
    fun `E11 Enter at the end opens an empty item below`() {
        assertThat(
            LineSplit.of("Socks\n"),
        ).isEqualTo(LineSplit("Socks", listOf(""), insertAbove = false, isEnter = true))
    }

    @Test
    fun `E11 Enter at the start keeps the text and opens an empty item above`() {
        val split = LineSplit.of("\nSocks")

        assertThat(split).isEqualTo(LineSplit("Socks", listOf(""), insertAbove = true, isEnter = true))
        assertThat(split.keptCursor).isEqualTo(0)
    }

    @Test
    fun `Enter in an empty item opens another empty item below`() {
        assertThat(LineSplit.of("\n")).isEqualTo(LineSplit("", listOf(""), insertAbove = false, isEnter = true))
    }

    @Test
    fun `E12 a paste keeps the first line and adds each non-blank line below`() {
        assertThat(LineSplit.of("Hat\nSocks\n\n  Shirt  \n"))
            .isEqualTo(LineSplit("Hat", listOf("Socks", "Shirt"), insertAbove = false, isEnter = false))
    }
}
