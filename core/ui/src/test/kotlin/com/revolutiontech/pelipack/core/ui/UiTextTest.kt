package com.revolutiontech.pelipack.core.ui

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class UiTextTest {
    private val resources = ApplicationProvider.getApplicationContext<Context>().resources

    @Test
    fun `Res resolves a plain string`() {
        assertThat(UiText.Res(R.string.core_ui_untitled_list).resolve(resources)).isEqualTo("Untitled list")
    }

    @Test
    fun `L2 Plural resolves quantity and format arguments`() {
        val text = UiText.Plural(R.plurals.core_ui_done_progress, count = 3, args = listOf(3, 12))

        assertThat(text.resolve(resources)).isEqualTo("3 of 12 done")
    }

    @Test
    fun `Plural uses the count as its argument by default`() {
        assertThat(UiText.Plural(R.plurals.core_ui_selected_count, 1).resolve(resources)).isEqualTo("1 selected")
    }
}
