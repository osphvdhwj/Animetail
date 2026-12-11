package eu.kanade.tachiyomi.ui.player.controls.components

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.vivvvek.seeker.Segment
import eu.kanade.presentation.design.DS
import kotlinx.collections.immutable.ImmutableList

// From https://github.com/MakD/AFinity/blob/master/app/src/main/java/com/makd/afinity/ui/player/components/TrickplayPreview.kt
@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun ThumbnailPreview(
    visible: Boolean,
    image: ImageBitmap?,
    positionS: Long,
    durationS: Long,
    chapters: ImmutableList<Segment>,
    modifier: Modifier = Modifier,
) {
    var cachedImage by remember { mutableStateOf<ImageBitmap?>(null) }
    if (image != null) cachedImage = image
    val activeImage = image ?: cachedImage

    val layoutDirection = LocalLayoutDirection.current
    val (previewWidth, previewHeight) =
        remember(activeImage) {
            if (activeImage != null) {
                val width = activeImage.width.toFloat()
                val height = activeImage.height.toFloat()
                val aspectRatio = width / height

                if (aspectRatio < 16f / 9f) {
                    124.dp * aspectRatio to 124.dp
                } else {
                    220.dp to 124.dp
                }
            } else {
                220.dp to 124.dp
            }
        }

    val seekingChapter = chapters.lastOrNull { it.start <= positionS }

    val safeDrawingPadding = WindowInsets.safeDrawing.asPaddingValues()
    val startInset = safeDrawingPadding.calculateStartPadding(layoutDirection)
    val endInset = safeDrawingPadding.calculateEndPadding(layoutDirection)

    AnimatedVisibility(
        visible = visible && activeImage != null,
        enter = fadeIn(DS.Motion.fast()),
        exit = fadeOut(DS.Motion.fast()),
        modifier = modifier,
    ) {
        if (activeImage != null) {
            BoxWithConstraints {
                val screenWidth = maxWidth
                val timerWidth = 96.dp // Width + padding.extraSmall
                val seekbarWidth = screenWidth - timerWidth - timerWidth

                val progress = if (durationS > 0f) {
                    (positionS.toFloat() / durationS.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }

                val targetX = startInset + timerWidth + (seekbarWidth * progress)

                val minX = startInset + DS.Spacing.sm
                val maxX = (screenWidth - previewWidth - endInset - DS.Spacing.sm).coerceAtLeast(minX)

                val constrainedX = when {
                    targetX - previewWidth / 2 < minX -> minX
                    targetX + previewWidth / 2 > screenWidth - endInset - DS.Spacing.sm -> maxX
                    else -> targetX - previewWidth / 2
                }

                Box(
                    modifier = Modifier
                        .offset(x = constrainedX)
                        .size(previewWidth, previewHeight)
                        .clip(DS.radiusSmall)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f)),
                ) {
                    Image(
                        bitmap = activeImage,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )

                    val totalSeconds = positionS.coerceAtLeast(0)
                    val hours = totalSeconds / 3600
                    val minutes = (totalSeconds % 3600) / 60
                    val seconds = totalSeconds % 60
                    val timeLabel = if (hours > 0) {
                        "%d:%02d:%02d".format(hours, minutes, seconds)
                    } else {
                        "%02d:%02d".format(minutes, seconds)
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(DS.Spacing.sm)
                            .clip(DS.radiusSmall)
                            .background(Color.Black.copy(alpha = 0.72f))
                            .padding(horizontal = DS.Spacing.sm, vertical = DS.Spacing.xs),
                    ) {
                        Text(
                            text = timeLabel,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    AnimatedContent(
                        targetState = seekingChapter,
                        transitionSpec = {
                            fadeIn(animationSpec = DS.Motion.fast()) togetherWith
                                fadeOut(animationSpec = DS.Motion.fast()) using
                                SizeTransform(clip = false)
                        },
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier.align(Alignment.BottomStart).padding(DS.Spacing.sm),
                        label = "ChapterNameAnimation",
                    ) { chapterName ->
                        if (chapterName?.name?.isEmpty() == false) {
                            Box(
                                modifier = Modifier
                                    .clip(DS.radiusSmall)
                                    .background(Color.Black.copy(alpha = 0.65f))
                                    .padding(horizontal = DS.Spacing.sm, vertical = DS.Spacing.xs),
                            ) {
                                Text(
                                    text = chapterName.name,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
