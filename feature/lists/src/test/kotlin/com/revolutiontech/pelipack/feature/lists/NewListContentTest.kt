package com.revolutiontech.pelipack.feature.lists

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.revolutiontech.pelipack.core.designsystem.theme.PelipackTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w320dp-h640dp-mdpi")
class NewListContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `N-11 Create stays on screen when there are more templates than fit`() {
        val templates = (1L..12L).map {
            TemplateOption(id = it, name = "Template $it", itemCount = 3, isSelected = false)
        }
        composeRule.setContent {
            PelipackTheme {
                // Shorter than the sheet needs for twelve templates, as on a small phone.
                Box(Modifier.fillMaxWidth().height(400.dp).clipToBounds()) {
                    NewListContent(
                        uiState = NewListUiState(isLoading = false, templates = templates),
                        nameState = rememberTextFieldState(),
                        onToggleTemplate = {},
                        onTripDatesChange = {},
                        onCreate = {},
                        onOpenTemplates = {},
                    )
                }
            }
        }

        composeRule.onNodeWithText("Create").assertIsDisplayed()
    }
}
