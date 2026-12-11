package eu.kanade.tachiyomi.ui.player.controls

import eu.kanade.presentation.design.bouncyClickable

import eu.kanade.presentation.design.DS
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.player.controls.components.ControlsButton
import eu.kanade.tachiyomi.ui.player.controls.components.ControlsGroup
import eu.kanade.tachiyomi.ui.player.controls.components.ControlsSurface

@Composable
fun TopLeftPlayerControls(
    animeTitle: String,
    mediaTitle: String,
    onTitleClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    buttonSize: Dp = DS.Size.playerControlButton,
) {
    ControlsGroup(modifier = modifier) {
        ControlsButton(
            icon = Icons.AutoMirrored.Default.ArrowBack,
            title = "Back",
            onClick = onBackClick,
            buttonSize = buttonSize,
        )
        if (animeTitle.isNotBlank() || mediaTitle.isNotBlank()) {
            ControlsSurface(
                modifier = Modifier
                    .height(buttonSize)
                    .bouncyClickable(onClick = onTitleClick),
                shape = RoundedCornerShape(50),
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = DS.Spacing.lg),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    val titleText = buildAnnotatedString {
                        if (animeTitle.isNotBlank()) {
                            withStyle(
                                SpanStyle(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                ),
                            ) {
                                append(animeTitle)
                            }
                        }
                        if (mediaTitle.isNotBlank()) {
                            withStyle(
                                SpanStyle(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                                    fontWeight = FontWeight.Medium,
                                ),
                            ) {
                                if (animeTitle.isNotBlank()) {
                                    append(" ${Typography.bullet} ")
                                }
                                append(mediaTitle)
                            }
                        }
                    }
                    Text(
                        text = titleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = FontFamily.Monospace,
                        ),
                        modifier = Modifier.basicMarquee(),
                    )
                }
            }
        }
    }
}

@Preview
@Composable
fun TopLeftPlayerControlsPreview() {
    TopLeftPlayerControls(
        animeTitle = "Bleach",
        mediaTitle = "Episode 1 - A Shinigami is born",
        onTitleClick = {},
        onBackClick = {},
    )
}
