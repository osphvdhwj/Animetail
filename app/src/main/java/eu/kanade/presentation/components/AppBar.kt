package eu.kanade.presentation.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu as MaterialDropdownMenu
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import tachiyomi.presentation.core.components.AppIconButton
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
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
import eu.kanade.presentation.design.appearanceSurface
import tachiyomi.presentation.core.design.AppearanceSurfaceCategory
import tachiyomi.presentation.core.design.LocalAppearanceBackdropBlur
import tachiyomi.presentation.core.design.LocalAppearanceSurfaceCategory
import tachiyomi.presentation.core.design.LocalIosMode
import tachiyomi.presentation.core.design.iosStandardSpec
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
    titleSurface: Boolean = true,
    compact: Boolean = false,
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
        titleSurface = titleSurface,
        compact = compact,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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
    titleSurface: Boolean = true,
    compact: Boolean = false,
) {
    // Top bar stays static: no scroll-driven title collapse, scale, or stretch.
    val iosConfig = LocalIosMode.current

    // The top bar has no full-width container. Only its floating controls draw a blurred
    // capsule, so the screen stays visible and transparent between and around them.
    CompositionLocalProvider(
        LocalAppearanceSurfaceCategory provides AppearanceSurfaceCategory.TOP_BAR,
    ) {
        TopAppBar(
            modifier = modifier,
            navigationIcon = {
                AnimatedContent(
                    targetState = isActionMode,
                    transitionSpec = {
                        (scaleIn(initialScale = 0.78f, animationSpec = DS.Motion.pop()) + fadeIn(DS.Motion.fast()))
                            .togetherWith(scaleOut(targetScale = 0.78f) + fadeOut(DS.Motion.fast()))
                    },
                    label = "appbar_nav_icon",
                ) { actionMode ->
                    if (actionMode) {
                        val interactionSource = remember { MutableInteractionSource() }
                        AppIconButton(interactionSource = interactionSource, onClick = onCancelActionMode) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(MR.strings.action_cancel),
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    } else {
                        navigateUp?.let {
                            val interactionSource = remember { MutableInteractionSource() }
                            AppIconButton(interactionSource = interactionSource, onClick = it) {
                                UpIcon(navigationIcon = navigationIcon)
                            }
                        }
                    }
                }
            },
            title = {
                // iOS Mode keeps the title as plain text instead of a large floating capsule.
                if (titleSurface && !iosConfig.enabled) {
                    FloatingTopBarPill { titleContent() }
                } else {
                    val titleStartOffset = if (iosConfig.enabled && navigateUp == null) {
                        // Counter the TopAppBar's 16dp title inset down to the 8dp standard inset.
                        DS.Spacing.topBarStartInset - DS.Spacing.lg
                    } else {
                        0.dp
                    }
                    Box(
                        modifier = Modifier
                            .offset(x = titleStartOffset)
                            .then(if (iosConfig.enabled) Modifier else Modifier.padding(horizontal = DS.Spacing.xs)),
                    ) {
                        titleContent()
                    }
                }
            },
            actions = {
                actions()
                // Consistent 8-12dp end inset so the 3-dots sits flush at the far right edge.
                Spacer(modifier = Modifier.width(DS.Spacing.topBarEndInset))
            },
            expandedHeight = if (compact) DS.Size.toolbarCompact else TopAppBarDefaults.TopAppBarExpandedHeight,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                actionIconContentColor = MaterialTheme.colorScheme.onSurface,
            ),
            scrollBehavior = scrollBehavior,
        )
    }
}

/**
 * Shared floating glass capsule for the title/search area of a top bar. The outside stays
 * fully transparent; inside it uses the shared appearance surface so Haze blurs whatever
 * content scrolls behind it, with the normal translucent fallback when blur is off.
 */
@Composable
fun FloatingTopBarPill(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .padding(horizontal = DS.Spacing.xs)
            .appearanceSurface(
                shape = CircleShape,
                containerColor = DS.Surface.raised(),
                accentTint = MaterialTheme.colorScheme.primary,
                borderColor = DS.Surface.outline(),
                borderWidth = DS.strokeHairline,
                shadowElevation = DS.elevationNone,
                category = AppearanceSurfaceCategory.TOP_BAR,
            )
            .padding(horizontal = DS.Spacing.lg, vertical = DS.Spacing.sm),
        contentAlignment = Alignment.CenterStart,
    ) {
        content()
    }
}

/**
 * Full-width frosted header behind a top bar and an optional tab strip below it. The header blurs
 * the scrolling content behind it once, and its children skip their own blur pass so the same
 * content is not blurred several times.
 */
@Composable
fun TopBarBackdrop(
    modifier: Modifier = Modifier,
    tabs: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val iosEnabled = LocalIosMode.current.enabled
    // Keep the title/switcher row and the secondary tab row as separate glass surfaces.
    // The clear spacer between them is intentional and shared across top-level screens.
    val backdropBlur = if (iosEnabled) LocalAppearanceBackdropBlur.current else true
    CompositionLocalProvider(LocalAppearanceBackdropBlur provides backdropBlur) {
        Column(modifier = modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (iosEnabled) {
                            Modifier
                        } else {
                            Modifier.appearanceSurface(
                                shape = DS.radiusHeaderFlat,
                                containerColor = DS.Surface.raised(),
                                accentTint = MaterialTheme.colorScheme.primary,
                                borderColor = DS.Surface.outline(),
                                borderWidth = DS.strokeNone,
                                shadowElevation = DS.elevationNone,
                                category = AppearanceSurfaceCategory.TOP_BAR,
                            )
                        },
                    ),
            ) {
                content()
            }
            // Half the former row gap, left transparent so the two rows remain visually distinct.
            Spacer(modifier = Modifier.height(DS.Spacing.switcherTabsGap / 2))
            tabs?.let {
                // The tab capsules are separate frosted surfaces, not children of the title blur.
                CompositionLocalProvider(LocalAppearanceBackdropBlur provides false) {
                    it()
                }
            }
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
            val pillAlpha = if (isSystemInDarkTheme()) DS.Opacity.badgeDark else DS.Opacity.badgeLight
            Pill(
                text = "$count",
                modifier = Modifier.padding(start = DS.Spacing.inline),
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = pillAlpha),
                fontSize = DS.TypeScale.body,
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
    useAnimetailOverflowStyle: Boolean = true,
) {
    var showMenu by remember { mutableStateOf(false) }

    actions.forEach { action ->
        when (action) {
            is AppBar.Action -> {
                val interactionSource = remember(action.title) { MutableInteractionSource() }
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
                    AppIconButton(
                        interactionSource = interactionSource,
                        onClick = action.onClick,
                        enabled = action.enabled,
                    ) {
                        Icon(
                            imageVector = action.icon,
                            tint = action.iconTint ?: MaterialTheme.colorScheme.onSurface,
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
        if (useAnimetailOverflowStyle) {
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
                AppIconButton(onClick = { showMenu = !showMenu }) {
                    Icon(
                        Icons.Rounded.MoreVert,
                        contentDescription = stringResource(MR.strings.action_menu_overflow_description),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            MaterialDropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false },
            ) {
                overflowActions.forEach { action ->
                    AppDropdownMenuItem(
                        onClick = {
                            action.onClick()
                            showMenu = false
                        },
                        text = { Text(action.title, fontWeight = FontWeight.Normal) },
                    )
                }
            }
        } else {
            Box {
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
                    val overflowInteractionSource = remember { MutableInteractionSource() }
                    val overflowRotation by animateFloatAsState(
                        targetValue = if (showMenu) 90f else 0f,
                        animationSpec = DS.Motion.pop(),
                        label = "overflow_icon_rotation",
                    )
                    AppIconButton(
                        interactionSource = overflowInteractionSource,
                        onClick = { showMenu = !showMenu },
                    ) {
                        Icon(
                            Icons.Rounded.MoreVert,
                            contentDescription = stringResource(MR.strings.action_menu_overflow_description),
                            modifier = Modifier.rotate(overflowRotation),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                MaterialDropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                ) {
                    overflowActions.forEach { action ->
                        AppDropdownMenuItem(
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
    titleSurface: Boolean = true,
    compact: Boolean = false,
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

    // iOS Mode search bar expand/collapse morph: the bar widens and settles with a spring.
    val iosConfig = LocalIosMode.current
    val searchMorph by animateFloatAsState(
        targetValue = if (searchQuery != null) 1f else 0f,
        animationSpec = if (iosConfig.motionActive) iosStandardSpec() else tween(durationMillis = 0),
        label = "ios_search_morph",
    )

    AppBar(
        modifier = if (iosConfig.motionActive) {
            modifier.graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 0.5f)
                val morphScale = 0.94f + 0.06f * searchMorph
                scaleX = morphScale
            }
        } else {
            modifier
        },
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
                    fontSize = DS.TypeScale.toolbarSearch,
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
                        contentPadding = PaddingValues(horizontal = DS.Spacing.none, vertical = DS.Spacing.xs),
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
                                    fontSize = DS.TypeScale.titleSmall,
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
                        AppIconButton(
                            onClick = {
                                shouldAutoFocus = true
                                onChangeSearchQuery("")
                            },
                        ) {
                            Icon(
                                Icons.Rounded.Search,
                                contentDescription = stringResource(MR.strings.action_search),
                                tint = MaterialTheme.colorScheme.onSurface,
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
                        AppIconButton(
                            onClick = {
                                if (textFieldValueState.text.isNotEmpty()) {
                                    pendingSentQueries.addLast("")
                                }
                                textFieldValueState = TextFieldValue("")
                                onChangeSearchQuery("")
                                focusRequester.requestFocus()
                                keyboardController?.show()
                            },
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = stringResource(MR.strings.action_reset),
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            key("actions") { actions() }
        },
        isActionMode = false,
        scrollBehavior = scrollBehavior,
        // The normal title may already be a floating switcher; an open search field always
        // gets its own floating capsule.
        titleSurface = titleSurface || searchQuery != null,
        compact = compact,
    )
}

@Composable
fun UpIcon(
    modifier: Modifier = Modifier,
    navigationIcon: ImageVector? = null,
) {
    val icon = navigationIcon
        ?: Icons.AutoMirrored.Rounded.ArrowBack
    Icon(
        imageVector = icon,
        contentDescription = stringResource(MR.strings.action_bar_up_description),
        modifier = modifier,
        tint = MaterialTheme.colorScheme.onSurface,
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