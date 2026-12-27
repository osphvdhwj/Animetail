package eu.kanade.presentation.browse.components

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import eu.kanade.domain.source.service.SourcePreferences
import org.junit.Assert.assertEquals
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BrowseSourcesControlsTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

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
