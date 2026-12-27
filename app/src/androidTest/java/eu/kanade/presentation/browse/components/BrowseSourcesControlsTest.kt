package eu.kanade.presentation.browse.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import eu.kanade.domain.source.service.SourcePreferences
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class BrowseSourcesControlsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun searchFieldForwardsInputAndKeepsControlledValue() {
        val query = mutableStateOf("")
        composeRule.setContent {
            MaterialTheme {
                BrowseSourcesControls(
                    query = query.value,
                    onQueryChange = { query.value = it },
                    onSortChange = {},
                )
            }
        }

        composeRule.onNodeWithTag("browse-source-search").performTextInput("anime")
        composeRule.runOnIdle {
            assertEquals("anime", query.value)
        }
    }

    @Test
    fun languageSortSelectionCallsBackAndClosesMenu() {
        val selected = mutableStateOf<SourcePreferences.BrowseSourceSort?>(null)
        composeRule.setContent {
            MaterialTheme {
                BrowseSourcesControls(
                    query = "",
                    onQueryChange = {},
                    onSortChange = { selected.value = it },
                )
            }
        }

        composeRule.onNodeWithTag("browse-source-sort").performClick()
        composeRule.onNodeWithTag("browse-source-sort-language").performClick()

        composeRule.runOnIdle {
            assertEquals(SourcePreferences.BrowseSourceSort.LANGUAGE, selected.value)
        }
        composeRule.onNodeWithTag("browse-source-sort-language").assertDoesNotExist()
    }

    @Test
    fun pinnedFirstSortSelectionIsNotConfusedWithNameOrLanguage() {
        val selected = mutableStateOf<SourcePreferences.BrowseSourceSort?>(null)
        composeRule.setContent {
            MaterialTheme {
                BrowseSourcesControls(
                    query = "",
                    onQueryChange = {},
                    onSortChange = { selected.value = it },
                )
            }
        }

        composeRule.onNodeWithTag("browse-source-sort").performClick()
        composeRule.onNodeWithTag("browse-source-sort-pinned-first").performClick()

        composeRule.runOnIdle {
            assertEquals(SourcePreferences.BrowseSourceSort.PINNED_FIRST, selected.value)
        }
    }
}
