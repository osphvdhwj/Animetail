package eu.kanade.presentation.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults.rememberTooltipPositionProvider
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.bouncyPress
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.Pill
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.clearFocusOnSoftKeyboardHide
import tachiyomi.presentation.core.util.runOnEnterKeyPressed
import tachiyomi.presentation.core.util.secondaryItemAlpha

@Composable
fun AppBar(
    title: String?,
    modifier: Modifier = Modifier,
    backgroundColor: Color? = null,
    // Text
    subtitle: String? = null,
    // Up button
    navigateUp: (() -> Unit)? = null,
    navigationIcon: ImageVector? = null,
    // Menu
    actions: @Composable RowScope.() -> Unit = {},
    // Action mode
    actionModeCounter: Int = 0,
    onCancelActionMode: () -> Unit = {},
    actionModeActions: @Composable RowScope.() -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    val isActionMode by remember(actionModeCounter) {
        derivedStateOf { actionModeCounter > 0 }
    }

    AppBar(
        modifier = modifier,
        backgroundColor = backgroundColor,
        titleContent = {
            if (isActionMode) {
                AppBarTitle(actionModeCounter.toString())
            } else {
                AppBarTitle(title, subtitle = subtitle)
            }
        },
        navigateUp = navigateUp,
        navigationIcon = navigationIcon,
        actions = {
            if (isActionMode) {
                actionModeActions()
            } else {
                actions()
            }
        },
        isActionMode = isActionMode,
        onCancelActionMode = onCancelActionMode,
        scrollBehavior = scrollBehavior,
    )
}

@Composable
fun AppBar(
    // Title
    titleContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color? = null,
    // Up button
    navigateUp: (() -> Unit)? = null,
    navigationIcon: ImageVector? = null,
    // Menu
    actions: @Composable RowScope.() -> Unit = {},
    // Action mode
    isActionMode: Boolean = false,
    onCancelActionMode: () -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    Column(
        modifier = modifier,
    ) {
        TopAppBar(
            navigationIcon = {
                if (isActionMode) {
                    val cancelInteraction = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = onCancelActionMode,
                        interactionSource = cancelInteraction,
                        modifier = Modifier.bouncyPress(pressedScale = 0.88f, interactionSource = cancelInteraction),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(MR.strings.action_cancel),
                        )
                    }
                } else {
                    navigateUp?.let {
                        val upInteraction = remember { MutableInteractionSource() }
                        IconButton(
                            onClick = it,
                            interactionSource = upInteraction,
                            modifier = Modifier.bouncyPress(pressedScale = 0.88f, interactionSource = upInteraction),
                        ) {
                            UpIcon(navigationIcon = navigationIcon)
                        }
                    }
                }
            },
            title = titleContent,
            actions = actions,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = backgroundColor ?: if (isActionMode) {
                    DS.Glass.containerColorOverlay(0.96f)
                } else {
                    MaterialTheme.colorScheme.surfaceColorAtElevation(0.dp)
                },
            ),
            scrollBehavior = scrollBehavior,
        )
        if (isActionMode) {
            HorizontalDivider(
                thickness = DS.strokeHairline,
                color = DS.Glass.borderColor(0.32f),
            )
        }
    }
}

@Composable
fun AppBarTitle(
    title: String?,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    count: Int = 0,
) {
    if (count > 0) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title.orEmpty(),
                maxLines = 1,
                modifier = Modifier.weight(1f, false),
                overflow = TextOverflow.Ellipsis,
            )
            val pillAlpha = if (isSystemInDarkTheme()) 0.12f else 0.08f
            Pill(
                text = "$count",
                modifier = Modifier.padding(start = 4.dp),
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = pillAlpha),
                fontSize = 14.sp,
            )
        }
    } else {
        Column(modifier = modifier) {
            title?.let {
                Text(
                    text = it,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            subtitle?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.basicMarquee(
                        repeatDelayMillis = 2_000,
                    ),
                )
            }
        }
    }
}

@Composable
fun AppBarActions(
    actions: List<AppBar.AppBarAction>,
) {
    var showMenu by remember { mutableStateOf(false) }

    actions.forEach { action ->
        when (action) {
            is AppBar.Action -> {
                TooltipBox(
                    positionProvider = rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                    tooltip = {
                        PlainTooltip {
                            Text(action.title)
                        }
                    },
                    state = rememberTooltipState(),
                    focusable = false,
                ) {
                    val actionInteraction = remember(action.title) { MutableInteractionSource() }
                    IconButton(
                        onClick = action.onClick,
                        enabled = action.enabled,
                        interactionSource = actionInteraction,
                        modifier = Modifier.bouncyPress(
                            enabled = action.enabled,
                            pressedScale = 0.88f,
                            interactionSource = actionInteraction,
                        ),
                    ) {
                        Icon(
                            imageVector = action.icon,
                            tint = action.iconTint ?: LocalContentColor.current,
                            contentDescription = action.title,
                        )
                    }
                }
            }

            is AppBar.ActionCompose -> {
                action.content()
            }

            is AppBar.OverflowAction -> {}
        }
    }

    val overflowActions = actions.filterIsInstance<AppBar.OverflowAction>()
    if (overflowActions.isNotEmpty()) {
        TooltipBox(
            positionProvider = rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
            tooltip = {
                PlainTooltip {
                    Text(stringResource(MR.strings.action_menu_overflow_description))
                }
            },
            state = rememberTooltipState(),
            focusable = false,
        ) {
            val overflowInteraction = remember { MutableInteractionSource() }
            IconButton(
                onClick = { showMenu = !showMenu },
                interactionSource = overflowInteraction,
                modifier = Modifier.bouncyPress(pressedScale = 0.88f, interactionSource = overflowInteraction),
            ) {
                Icon(
                    Icons.Outlined.MoreVert,
                    contentDescription = stringResource(
                        MR.strings.action_menu_overflow_description,
                    ),
                )
            }
        }

        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
        ) {
            overflowActions.forEach { action ->
                DropdownMenuItem(
                    onClick = {
                        action.onClick()
                        showMenu = false
                    },
                    text = { Text(action.title, fontWeight = FontWeight.Normal) },
                )
            }
        }
    }
}

/**
 * @param searchEnabled Set to false if you don't want to show search action.
 * @param searchQuery If null, use normal toolbar.
 * @param placeholderText If null, [MR.strings.action_search_hint] is used.
 */
@Composable
fun SearchToolbar(
    searchQuery: String?,
    onChangeSearchQuery: (String?) -> Unit,
    modifier: Modifier = Modifier,
    titleContent: @Composable () -> Unit = {},
    navigateUp: (() -> Unit)? = null,
    searchEnabled: Boolean = true,
    placeholderText: String? = null,
    onSearch: (String) -> Unit = {},
    onClickCloseSearch: () -> Unit = { onChangeSearchQuery(null) },
    actions: @Composable RowScope.() -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    var shouldAutoFocus by rememberSaveable { mutableStateOf(searchQuery?.isEmpty() == true) }

    // Keep local TextFieldValue synced with external String state so async StateFlow updates
    // never cause dropped characters or cursor jumps, while external resets/tabs update cleanly.
    val pendingSentQueries = remember { ArrayDeque<String>() }
    var textFieldValueState by remember {
        val initialText = searchQuery.orEmpty()
        mutableStateOf(
            TextFieldValue(
                text = initialText,
                selection = TextRange(initialText.length),
            ),
        )
    }
    var lastSyncedQuery by remember { mutableStateOf(searchQuery) }

    if (searchQuery != lastSyncedQuery) {
        lastSyncedQuery = searchQuery
        if (searchQuery == null) {
            pendingSentQueries.clear()
            textFieldValueState = TextFieldValue("")
            shouldAutoFocus = false
        } else {
            val matchIndex = pendingSentQueries.indexOf(searchQuery)
            if (matchIndex >= 0) {
                repeat(matchIndex + 1) {
                    pendingSentQueries.removeFirst()
                }
            } else {
                pendingSentQueries.clear()
                if (searchQuery != textFieldValueState.text) {
                    textFieldValueState = TextFieldValue(
                        text = searchQuery,
                        selection = TextRange(searchQuery.length),
                    )
                }
            }
        }
    }

    var wasSearchOpen by remember { mutableStateOf(searchQuery != null) }
    LaunchedEffect(searchQuery != null) {
        val isSearchOpen = searchQuery != null
        if (wasSearchOpen && !isSearchOpen) {
            keyboardController?.hide()
            focusManager.clearFocus()
        }
        wasSearchOpen = isSearchOpen
    }

    val closeSearchAction: () -> Unit = {
        shouldAutoFocus = false
        pendingSentQueries.clear()
        keyboardController?.hide()
        focusManager.clearFocus()
        onClickCloseSearch()
    }

    BackHandler(enabled = searchQuery != null, onBack = closeSearchAction)

    AppBar(
        modifier = modifier,
        titleContent = {
            if (searchQuery == null) return@AppBar titleContent()

            LaunchedEffect(shouldAutoFocus) {
                if (shouldAutoFocus) {
                    shouldAutoFocus = false
                    focusRequester.requestFocus()
                    keyboardController?.show()
                }
            }

            val searchAndClearFocus: () -> Unit = f@{
                val currentQuery = textFieldValueState.text
                if (currentQuery.isBlank()) return@f
                if (currentQuery != searchQuery && pendingSentQueries.lastOrNull() != currentQuery) {
                    pendingSentQueries.addLast(currentQuery)
                    onChangeSearchQuery(currentQuery)
                }
                onSearch(currentQuery)
                focusManager.clearFocus()
                keyboardController?.hide()
            }

            BasicTextField(
                value = textFieldValueState,
                onValueChange = { newValue ->
                    val textChanged = newValue.text != textFieldValueState.text
                    textFieldValueState = newValue
                    if (textChanged) {
                        pendingSentQueries.addLast(newValue.text)
                        onChangeSearchQuery(newValue.text)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .runOnEnterKeyPressed(action = searchAndClearFocus)
                    .clearFocusOnSoftKeyboardHide(),
                textStyle = MaterialTheme.typography.titleMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Normal,
                    fontSize = 18.sp,
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { searchAndClearFocus() }),
                singleLine = true,
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                visualTransformation = visualTransformation,
                interactionSource = interactionSource,
                decorationBox = { innerTextField ->
                    TextFieldDefaults.DecorationBox(
                        value = textFieldValueState.text,
                        innerTextField = innerTextField,
                        enabled = true,
                        singleLine = true,
                        visualTransformation = visualTransformation,
                        interactionSource = interactionSource,
                        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 8.dp),
                        placeholder = {
                            Text(
                                modifier = Modifier.secondaryItemAlpha(),
                                text = (
                                    placeholderText ?: stringResource(
                                        MR.strings.action_search_hint,
                                    )
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Normal,
                                ),
                            )
                        },
                        container = {},
                    )
                },
            )
        },
        navigateUp = if (searchQuery == null) navigateUp else closeSearchAction,
        actions = {
            key("search") {
                if (!searchEnabled) {
                    // Don't show search action
                } else if (searchQuery == null) {
                    TooltipBox(
                        positionProvider = rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                        tooltip = {
                            PlainTooltip {
                                Text(stringResource(MR.strings.action_search))
                            }
                        },
                        state = rememberTooltipState(),
                        focusable = false,
                    ) {
                        val searchInteraction = remember { MutableInteractionSource() }
                        IconButton(
                            onClick = {
                                shouldAutoFocus = true
                                onChangeSearchQuery("")
                            },
                            interactionSource = searchInteraction,
                            modifier = Modifier.bouncyPress(pressedScale = 0.88f, interactionSource = searchInteraction),
                        ) {
                            Icon(
                                Icons.Outlined.Search,
                                contentDescription = stringResource(MR.strings.action_search),
                            )
                        }
                    }
                } else if (textFieldValueState.text.isNotEmpty() || searchQuery.isNotEmpty()) {
                    TooltipBox(
                        positionProvider = rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                        tooltip = {
                            PlainTooltip {
                                Text(stringResource(MR.strings.action_reset))
                            }
                        },
                        state = rememberTooltipState(),
                        focusable = false,
                    ) {
                        val clearInteraction = remember { MutableInteractionSource() }
                        IconButton(
                            onClick = {
                                if (textFieldValueState.text.isNotEmpty()) {
                                    pendingSentQueries.addLast("")
                                }
                                textFieldValueState = TextFieldValue("")
                                onChangeSearchQuery("")
                                focusRequester.requestFocus()
                                keyboardController?.show()
                            },
                            interactionSource = clearInteraction,
                            modifier = Modifier.bouncyPress(pressedScale = 0.88f, interactionSource = clearInteraction),
                        ) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = stringResource(MR.strings.action_reset),
                            )
                        }
                    }
                }
            }

            key("actions") { actions() }
        },
        isActionMode = false,
        scrollBehavior = scrollBehavior,
    )
}

@Composable
fun UpIcon(
    modifier: Modifier = Modifier,
    navigationIcon: ImageVector? = null,
) {
    val icon = navigationIcon
        ?: Icons.AutoMirrored.Outlined.ArrowBack
    Icon(
        imageVector = icon,
        contentDescription = stringResource(MR.strings.action_bar_up_description),
        modifier = modifier,
    )
}

sealed interface AppBar {
    sealed interface AppBarAction

    data class Action(
        val title: String,
        val icon: ImageVector,
        val iconTint: Color? = null,
        val onClick: () -> Unit,
        val enabled: Boolean = true,
    ) : AppBarAction

    data class ActionCompose(
        val title: String,
        val content: @Composable () -> Unit,
    ) : AppBarAction

    data class OverflowAction(
        val title: String,
        val onClick: () -> Unit,
    ) : AppBarAction
}