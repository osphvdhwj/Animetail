package eu.kanade.presentation.browse

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import eu.kanade.presentation.browse.anime.AnimeSourceUiModel
import eu.kanade.presentation.browse.anime.AnimeSourcesScreen
import eu.kanade.presentation.browse.manga.MangaSourceUiModel
import eu.kanade.presentation.browse.manga.MangaSourcesScreen
import eu.kanade.tachiyomi.ui.browse.anime.source.AnimeSourcesViewModel
import eu.kanade.tachiyomi.ui.browse.manga.source.MangaSourcesViewModel
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tachiyomi.domain.source.anime.model.AnimeSource
import tachiyomi.domain.source.manga.model.Source

@RunWith(AndroidJUnit4::class)
class BrowseSourcesScreensTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun animeState(collapsed: Set<String> = emptySet()) = AnimeSourcesViewModel.State(
        isLoading = false,
        items = persistentListOf(
            AnimeSourceUiModel.Header("en", isCategory = false),
            AnimeSourceUiModel.Item(AnimeSource(1L, "en", "Alpha Anime", true, false)),
            AnimeSourceUiModel.Item(AnimeSource(2L, "en", "Beta Anime", true, false)),
            AnimeSourceUiModel.Header("Drama", isCategory = true),
            AnimeSourceUiModel.Item(AnimeSource(3L, "en", "Drama Anime", true, false, category = "Drama")),
        ),
        collapsedSections = collapsed,
    )

    private fun mangaState(collapsed: Set<String> = emptySet()) = MangaSourcesViewModel.State(
        isLoading = false,
        items = listOf(
            MangaSourceUiModel.Header("en"),
            MangaSourceUiModel.Item(Source(11L, "en", "Alpha Manga", true, false)),
            MangaSourceUiModel.Header("ja"),
            MangaSourceUiModel.Item(Source(12L, "ja", "Japanese Manga", true, false)),
        ),
        collapsedSections = collapsed,
    )

    @Test
    fun animeSearchFiltersBeforeCountingEvenWhenTheSectionIsCollapsed() {
        composeRule.setContent {
            MaterialTheme {
                AnimeSourcesScreen(
                    state = animeState(setOf("anime:language:en")),
                    contentPadding = PaddingValues(),
                    onClickItem = { _, _ -> },
                    onClickDownloads = {},
                    onClickPin = {},
                    onLongClickItem = {},
                )
            }
        }

        composeRule.onNodeWithTag("browse-source-search").performTextInput("Alpha")
        composeRule.onNodeWithTag("anime-source-header-count-anime:language:en")
            .assertTextContains("(1)")
        composeRule.onNodeWithText("Alpha Anime", substring = true).assertDoesNotExist()
        composeRule.onNodeWithTag("anime-source-header-anime:category:Drama").assertDoesNotExist()
    }

    @Test
    fun animeCategoryAndLanguageCollapseKeysRemainIndependent() {
        val collapsed = mutableStateOf(setOf("anime:category:Drama"))
        composeRule.setContent {
            MaterialTheme {
                AnimeSourcesScreen(
                    state = animeState(collapsed.value),
                    contentPadding = PaddingValues(),
                    onClickItem = { _, _ -> },
                    onClickDownloads = {},
                    onClickPin = {},
                    onLongClickItem = {},
                    onToggleCollapsedSection = { key ->
                        collapsed.value = if (key in collapsed.value) collapsed.value - key else collapsed.value + key
                    },
                )
            }
        }

        composeRule.onNodeWithText("Alpha Anime", substring = true).assertExists()
        composeRule.onNodeWithText("Drama Anime", substring = true).assertDoesNotExist()
        composeRule.onNodeWithTag("anime-source-header-anime:language:en").performClick()
        composeRule.onNodeWithText("Alpha Anime", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Drama Anime", substring = true).assertDoesNotExist()
        composeRule.runOnIdle {
            assertEquals(setOf("anime:category:Drama", "anime:language:en"), collapsed.value)
        }
    }

    @Test
    fun mangaLanguageSectionsCollapseIndependently() {
        val collapsed = mutableStateOf(setOf("manga:language:en"))
        composeRule.setContent {
            MaterialTheme {
                MangaSourcesScreen(
                    state = mangaState(collapsed.value),
                    contentPadding = PaddingValues(),
                    onClickItem = { _, _ -> },
                    onClickDownloads = {},
                    onClickPin = {},
                    onLongClickItem = {},
                    onToggleCollapsedSection = { key ->
                        collapsed.value = if (key in collapsed.value) collapsed.value - key else collapsed.value + key
                    },
                )
            }
        }

        composeRule.onNodeWithText("Alpha Manga", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Japanese Manga", substring = true).assertExists()
        composeRule.onNodeWithTag("manga-source-header-count-manga:language:ja").assertTextContains("(1)")
        composeRule.onNodeWithTag("manga-source-header-manga:language:ja").performClick()
        composeRule.onNodeWithText("Japanese Manga", substring = true).assertDoesNotExist()
        composeRule.runOnIdle {
            assertEquals(setOf("manga:language:en", "manga:language:ja"), collapsed.value)
        }
    }

    @Test
    fun animeSearchQueryRestoresAfterComposeStateRecreation() {
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            MaterialTheme {
                AnimeSourcesScreen(
                    state = animeState(),
                    contentPadding = PaddingValues(),
                    onClickItem = { _, _ -> },
                    onClickDownloads = {},
                    onClickPin = {},
                    onLongClickItem = {},
                )
            }
        }

        composeRule.onNodeWithTag("browse-source-search").performTextInput("Beta")
        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.onNodeWithTag("browse-source-search").assertTextContains("Beta")
        composeRule.onNodeWithText("Beta Anime", substring = true).assertExists()
        composeRule.onNodeWithText("Alpha Anime", substring = true).assertDoesNotExist()
    }
}
