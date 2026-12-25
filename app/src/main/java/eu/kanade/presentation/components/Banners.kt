package eu.kanade.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.util.fastForEach
import eu.kanade.presentation.design.DS
import tachiyomi.presentation.core.design.AppearanceSurfaceCategory
import tachiyomi.presentation.core.design.appearanceSurface
import androidx.compose.ui.util.fastMap
import androidx.compose.ui.util.fastMaxBy
import dev.icerock.moko.resources.StringResource
import eu.kanade.presentation.components.libraryprogress.LibraryProgressBanner
import eu.kanade.tachiyomi.data.library.LibraryJobState
import tachiyomi.domain.library.service.LibraryPreferences.ProgressBannerStyle
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

val DownloadedOnlyBannerBackgroundColor
    @Composable get() = MaterialTheme.colorScheme.tertiary
val IncognitoModeBannerBackgroundColor
    @Composable get() = MaterialTheme.colorScheme.primary
val IndexingBannerBackgroundColor
    @Composable get() = MaterialTheme.colorScheme.secondary

@Composable
private fun FoldingWarningBannerSlot(
    visible: Boolean,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(
            expandFrom = Alignment.Top,
            animationSpec = DS.Motion.foldFast(),
        ) + fadeIn(DS.Motion.fast()),
        exit = shrinkVertically(
            shrinkTowards = Alignment.Top,
            animationSpec = DS.Motion.foldFast(),
        ) + fadeOut(DS.Motion.fast()),
        content = { content() },
    )
}

@Composable
fun WarningBanner(
    textRes: StringResource,
    modifier: Modifier = Modifier,
) {
    Text(
        text = stringResource(textRes),
        modifier = modifier
            .fillMaxWidth()
            .appearanceSurface(
                shape = DS.radiusSmall,
                containerColor = MaterialTheme.colorScheme.error,
                accentTint = MaterialTheme.colorScheme.error,
                borderColor = MaterialTheme.colorScheme.error,
                borderWidth = DS.strokeNone,
                shadowElevation = DS.elevationNone,
            )
            .padding(DS.Spacing.lg),
        color = MaterialTheme.colorScheme.onError,
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
    )
}

/**
 * Stacks the app state banners under the status bar. Only the topmost visible banner pads for the
 * status bar.
 *
 * @param libraryJobs running library updates, syncs, backups and restores; `null` hides their banner.
 * @param onCancelLibraryJobs stops the running library updates and syncs.
 */
@Composable
fun AppStateBanners(
    downloadedOnlyMode: Boolean,
    incognitoMode: Boolean,
    indexing: Boolean,
    libraryJobs: LibraryJobState?,
    progressBannerStyle: ProgressBannerStyle,
    progressBannerExpanded: Boolean,
    onProgressBannerExpandedChange: (Boolean) -> Unit,
    onCancelLibraryJobs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val mainInsets = WindowInsets.statusBars
    val mainInsetsTop = mainInsets.getTop(density)
    // The banner keeps the last running jobs while it slides away, instead of an empty state.
    var lastRunningJobs by remember { mutableStateOf(LibraryJobState()) }
    val runningJobs = libraryJobs?.takeUnless { it.isIdle }
    LaunchedEffect(runningJobs) { runningJobs?.let { lastRunningJobs = it } }

    SubcomposeLayout(modifier = modifier) { constraints ->
        val progressPlaceable = subcompose(0) {
            AnimatedVisibility(
                visible = runningJobs != null,
                enter = expandVertically(animationSpec = DS.Motion.foldFast()) + fadeIn(DS.Motion.fast()),
                exit = shrinkVertically(animationSpec = DS.Motion.foldFast()) + fadeOut(DS.Motion.fast()),
            ) {
                LibraryProgressBanner(
                    state = runningJobs ?: lastRunningJobs,
                    style = progressBannerStyle,
                    expanded = progressBannerExpanded,
                    onExpandedChange = onProgressBannerExpandedChange,
                    onCancel = onCancelLibraryJobs,
                    modifier = Modifier.windowInsetsPadding(mainInsets),
                )
            }
        }.fastMap { it.measure(constraints) }
        val progressHeight = progressPlaceable.fastMaxBy { it.height }?.height ?: 0

        val indexingPlaceable = subcompose(1) {
            FoldingWarningBannerSlot(visible = indexing) {
                val top = (mainInsetsTop - progressHeight).coerceAtLeast(0)
                IndexingDownloadBanner(
                    modifier = Modifier.windowInsetsPadding(WindowInsets(top = top)),
                )
            }
        }.fastMap { it.measure(constraints) }
        val indexingHeight = indexingPlaceable.fastMaxBy { it.height }?.height ?: 0

        val downloadedOnlyPlaceable = subcompose(2) {
            FoldingWarningBannerSlot(visible = downloadedOnlyMode) {
                val top = (mainInsetsTop - progressHeight - indexingHeight).coerceAtLeast(0)
                DownloadedOnlyModeBanner(
                    modifier = Modifier.windowInsetsPadding(WindowInsets(top = top)),
                )
            }
        }.fastMap { it.measure(constraints) }
        val downloadedOnlyHeight = downloadedOnlyPlaceable.fastMaxBy { it.height }?.height ?: 0

        val incognitoPlaceable = subcompose(3) {
            FoldingWarningBannerSlot(visible = incognitoMode) {
                val top = (mainInsetsTop - progressHeight - indexingHeight - downloadedOnlyHeight).coerceAtLeast(0)
                IncognitoModeBanner(
                    modifier = Modifier.windowInsetsPadding(WindowInsets(top = top)),
                )
            }
        }.fastMap { it.measure(constraints) }
        val incognitoHeight = incognitoPlaceable.fastMaxBy { it.height }?.height ?: 0

        val indexingTop = progressHeight
        val downloadedOnlyTop = indexingTop + indexingHeight
        val incognitoTop = downloadedOnlyTop + downloadedOnlyHeight
        layout(constraints.maxWidth, incognitoTop + incognitoHeight) {
            progressPlaceable.fastForEach { it.place(0, 0) }
            indexingPlaceable.fastForEach { it.place(0, indexingTop) }
            downloadedOnlyPlaceable.fastForEach { it.place(0, downloadedOnlyTop) }
            incognitoPlaceable.fastForEach { it.place(0, incognitoTop) }
        }
    }
}

@Composable
private fun DownloadedOnlyModeBanner(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(MR.strings.label_downloaded_only),
        modifier = Modifier
            .appearanceSurface(
                shape = DS.radiusSmall,
                containerColor = DownloadedOnlyBannerBackgroundColor,
                accentTint = DownloadedOnlyBannerBackgroundColor,
                borderColor = DownloadedOnlyBannerBackgroundColor,
                borderWidth = DS.strokeNone,
                shadowElevation = DS.elevationNone,
                category = AppearanceSurfaceCategory.TOP_BAR,
            )
            .fillMaxWidth()
            .padding(DS.Spacing.xs)
            .then(modifier),
        color = MaterialTheme.colorScheme.onTertiary,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.labelMedium,
    )
}

@Composable
private fun IncognitoModeBanner(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(MR.strings.pref_incognito_mode),
        modifier = Modifier
            .appearanceSurface(
                shape = DS.radiusSmall,
                containerColor = IncognitoModeBannerBackgroundColor,
                accentTint = IncognitoModeBannerBackgroundColor,
                borderColor = IncognitoModeBannerBackgroundColor,
                borderWidth = DS.strokeNone,
                shadowElevation = DS.elevationNone,
                category = AppearanceSurfaceCategory.TOP_BAR,
            )
            .fillMaxWidth()
            .padding(DS.Spacing.xs)
            .then(modifier),
        color = MaterialTheme.colorScheme.onPrimary,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.labelMedium,
    )
}

@Composable
private fun IndexingDownloadBanner(modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    Row(
        modifier = Modifier
            .appearanceSurface(
                shape = DS.radiusSmall,
                containerColor = IndexingBannerBackgroundColor,
                accentTint = IndexingBannerBackgroundColor,
                borderColor = IndexingBannerBackgroundColor,
                borderWidth = DS.strokeNone,
                shadowElevation = DS.elevationNone,
                category = AppearanceSurfaceCategory.TOP_BAR,
            )
            .fillMaxWidth()
            .padding(DS.Spacing.sm)
            .then(modifier),
        horizontalArrangement = Arrangement.Center,
    ) {
        var textHeight by remember { mutableStateOf(DS.Spacing.none) }
        CircularProgressIndicator(
            modifier = Modifier.requiredSize(textHeight),
            color = MaterialTheme.colorScheme.onSecondary,
            strokeWidth = textHeight / 8,
        )
        Spacer(modifier = Modifier.width(DS.Spacing.sm))
        Text(
            text = stringResource(MR.strings.download_notifier_cache_renewal),
            color = MaterialTheme.colorScheme.onSecondary,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelMedium,
            onTextLayout = {
                with(density) {
                    textHeight = it.size.height.toDp()
                }
            },
        )
    }
}
