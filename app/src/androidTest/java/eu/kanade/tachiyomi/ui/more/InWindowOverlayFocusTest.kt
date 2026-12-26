package eu.kanade.tachiyomi.ui.more

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNode
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import eu.kanade.presentation.components.AppDropdownMenuItem
import eu.kanade.presentation.components.DropdownMenu
import tachiyomi.presentation.core.components.InWindowOverlay
import tachiyomi.presentation.core.components.InWindowOverlayRoot

@RunWith(AndroidJUnit4::class)
class InWindowOverlayFocusTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun focusAndPaneTitleRestoreAcrossNestedOverlayDismissal() {
        val firstVisible = mutableStateOf(false)
        val secondVisible = mutableStateOf(false)
        composeRule.setContent {
            var value by remember { mutableStateOf("") }
            InWindowOverlayRoot {
                Column {
                    BasicTextField(
                        value = value,
                        onValueChange = { value = it },
                        modifier = Modifier.testTag("background-input"),
                    )
                }
                InWindowOverlay(
                    visible = firstVisible.value,
                    onDismissRequest = { firstVisible.value = false },
                    paneTitle = "First overlay",
                ) {
                    Button(
                        modifier = Modifier.testTag("open-second"),
                        onClick = { secondVisible.value = true },
                    ) {
                        Text("Open second")
                    }
                }
                InWindowOverlay(
                    visible = secondVisible.value,
                    onDismissRequest = { secondVisible.value = false },
                    paneTitle = "Second overlay",
                ) {
                    Text("Second overlay content")
                }
            }
        }

        composeRule.onNodeWithTag("background-input").performClick().assertIsFocused()
        composeRule.runOnIdle { firstVisible.value = true }
        composeRule.onNode(paneTitle("First overlay")).assertExists().assertIsFocused()
        composeRule.onNodeWithTag("open-second").performClick()
        composeRule.onNode(paneTitle("Second overlay")).assertExists().assertIsFocused()

        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.onNodeWithTag("open-second").assertIsFocused()

        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.onNodeWithTag("background-input").assertIsFocused()
    }

    @Test
    fun onlyTopmostOverlayHandlesBackAndReceivesClicks() {
        val firstVisible = mutableStateOf(false)
        val secondVisible = mutableStateOf(false)
        val firstClicks = AtomicInteger()
        val secondClicks = AtomicInteger()
        composeRule.setContent {
            InWindowOverlayRoot {
                Button(
                    modifier = Modifier.testTag("open-first"),
                    onClick = { firstVisible.value = true },
                ) {
                    Text("Open first")
                }
                InWindowOverlay(
                    visible = firstVisible.value,
                    onDismissRequest = { firstVisible.value = false },
                    paneTitle = "First pane",
                ) {
                    Column {
                        Button(
                            modifier = Modifier.testTag("first-action"),
                            onClick = { firstClicks.incrementAndGet() },
                        ) {
                            Text("First action")
                        }
                        Button(
                            modifier = Modifier.testTag("open-second"),
                            onClick = { secondVisible.value = true },
                        ) {
                            Text("Open second")
                        }
                    }
                }
                InWindowOverlay(
                    visible = secondVisible.value,
                    onDismissRequest = { secondVisible.value = false },
                    paneTitle = "Second pane",
                ) {
                    Button(
                        modifier = Modifier.testTag("second-action"),
                        onClick = { secondClicks.incrementAndGet() },
                    ) {
                        Text("Second action")
                    }
                }
            }
        }

        composeRule.onNodeWithTag("open-first").performClick()
        composeRule.onNodeWithTag("open-second").performClick()
        composeRule.onNodeWithTag("second-action").performClick()
        assertEquals(0, firstClicks.get())
        assertEquals(1, secondClicks.get())

        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.onNode(paneTitle("Second pane")).assertDoesNotExist()
        composeRule.onNode(paneTitle("First pane")).assertExists()

        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.onNode(paneTitle("First pane")).assertDoesNotExist()
    }

    @Test
    fun scrimDismissesOnlyWhenEnabled() {
        val visible = mutableStateOf(true)
        val dismissOnScrimClick = mutableStateOf(false)
        composeRule.setContent {
            InWindowOverlayRoot {
                InWindowOverlay(
                    visible = visible.value,
                    onDismissRequest = { visible.value = false },
                    paneTitle = "Scrim pane",
                    dismissOnScrimClick = dismissOnScrimClick.value,
                ) {
                    Text("Scrim content")
                }
            }
        }

        composeRule.onRoot().performTouchInput { click(Offset(1f, 1f)) }
        composeRule.onNode(paneTitle("Scrim pane")).assertExists()

        composeRule.runOnIdle { dismissOnScrimClick.value = true }
        composeRule.onRoot().performTouchInput { click(Offset(1f, 1f)) }
        composeRule.onNode(paneTitle("Scrim pane")).assertDoesNotExist()
    }

    @Test
    fun disabledBackConsumptionLeavesOverlayVisible() {
        val backgroundBackCount = AtomicInteger()
        composeRule.setContent {
            InWindowOverlayRoot {
                BackHandler { backgroundBackCount.incrementAndGet() }
                InWindowOverlay(
                    visible = true,
                    onDismissRequest = {},
                    paneTitle = "Non-consuming pane",
                    consumeBack = false,
                ) {
                    Text("Overlay")
                }
            }
        }

        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        assertEquals(1, backgroundBackCount.get())
        composeRule.onNode(paneTitle("Non-consuming pane")).assertExists()
    }


    @Test
    fun dropdownMenuConsumesUnclaimedPointerEventsInsideItsBounds() {
        val dismissCount = AtomicInteger()
        val actionCount = AtomicInteger()
        composeRule.setContent {
            MaterialTheme {
                InWindowOverlayRoot {
                    Box(modifier = Modifier.size(48.dp)) {
                        DropdownMenu(
                            expanded = true,
                            onDismissRequest = { dismissCount.incrementAndGet() },
                        ) {
                            Text("Non-clickable menu area", modifier = Modifier.testTag("menu-body"))
                            AppDropdownMenuItem(
                                text = { Text("Menu action") },
                                onClick = { actionCount.incrementAndGet() },
                                modifier = Modifier.testTag("menu-action"),
                            )
                        }
                    }
                }
            }
        }

        composeRule.onNodeWithTag("menu-body").performTouchInput { click() }
        assertEquals(0, dismissCount.get())
        composeRule.onNodeWithTag("menu-action").performClick()
        assertEquals(1, actionCount.get())
        assertEquals(0, dismissCount.get())
    }

    private fun paneTitle(title: String) =
        SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, title)
}
