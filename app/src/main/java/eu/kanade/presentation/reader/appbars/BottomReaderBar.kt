package eu.kanade.presentation.reader.appbars

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import tachiyomi.presentation.core.components.AppIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.appearanceSurface
import tachiyomi.presentation.core.design.AppearanceSurfaceCategory
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.reader.setting.ReaderBottomButton
import eu.kanade.tachiyomi.ui.reader.setting.ReaderOrientation
import eu.kanade.tachiyomi.ui.reader.setting.ReadingMode
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
@Suppress("LongMethod")
fun BottomReaderBar(
    enabledButtons: Set<String>,
    backgroundColor: Color,
    readingMode: ReadingMode,
    onClickReadingMode: () -> Unit,
    orientation: ReaderOrientation,
    onClickOrientation: () -> Unit,
    cropEnabled: Boolean,
    onClickCropBorder: () -> Unit,
    onClickSettings: () -> Unit,
    dualPageSplitEnabled: Boolean,
    doublePages: Boolean,
    onClickWebView: (() -> Unit)?,
    onClickShare: (() -> Unit)?,
    onClickPageLayout: () -> Unit,
    onClickShiftPage: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DS.Spacing.screenHorizontal),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .appearanceSurface(
                    shape = DS.radiusPill,
                    containerColor = backgroundColor,
                    borderWidth = DS.strokeNone,
                    category = AppearanceSurfaceCategory.CONTROL,
                )
                .padding(horizontal = DS.Spacing.sm, vertical = DS.Spacing.xs),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (ReaderBottomButton.WebView.isIn(enabledButtons) && onClickWebView != null) {
                AppIconButton(onClick = onClickWebView) {
                    Icon(
                        imageVector = Icons.Outlined.Public,
                        contentDescription = stringResource(MR.strings.action_open_in_web_view),
                    )
                }
            }

            if (ReaderBottomButton.Share.isIn(enabledButtons) && onClickShare != null) {
                AppIconButton(onClick = onClickShare) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = stringResource(MR.strings.action_share),
                    )
                }
            }

            if (ReaderBottomButton.ReadingMode.isIn(enabledButtons)) {
                AppIconButton(onClick = onClickReadingMode) {
                    Icon(
                        painter = painterResource(readingMode.iconRes),
                        contentDescription = stringResource(MR.strings.viewer),
                    )
                }
            }

            if (ReaderBottomButton.Crop.isIn(enabledButtons)) {
                AppIconButton(onClick = onClickCropBorder) {
                    Icon(
                        painter = painterResource(
                            if (cropEnabled) R.drawable.ic_crop_24dp else R.drawable.ic_crop_off_24dp,
                        ),
                        tint = if (cropEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        contentDescription = stringResource(MR.strings.pref_crop_borders),
                    )
                }
            }

            if (ReaderBottomButton.Rotation.isIn(enabledButtons)) {
                AppIconButton(onClick = onClickOrientation) {
                    Icon(
                        imageVector = orientation.icon,
                        contentDescription = stringResource(MR.strings.pref_rotation_type),
                    )
                }
            }

            if (!dualPageSplitEnabled && ReaderBottomButton.PageLayout.isIn(enabledButtons)) {
                AppIconButton(onClick = onClickPageLayout) {
                    Icon(
                        painter = painterResource(R.drawable.ic_book_open_variant_24dp),
                        contentDescription = stringResource(TLMR.strings.page_layout),
                    )
                }
            }

            if (doublePages) {
                AppIconButton(onClick = onClickShiftPage) {
                    Icon(
                        painter = painterResource(R.drawable.ic_page_next_outline_24dp),
                        contentDescription = stringResource(TLMR.strings.shift_double_pages),
                    )
                }
            }

            AppIconButton(onClick = onClickSettings) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(MR.strings.action_settings),
                )
            }
        }
    }
}
