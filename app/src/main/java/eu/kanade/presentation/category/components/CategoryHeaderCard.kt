package eu.kanade.presentation.category.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import tachiyomi.presentation.core.components.material.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.presentation.design.DS
import tachiyomi.presentation.core.design.appearanceSurface
import eu.kanade.tachiyomi.util.system.toast

/**
 * Modern header banner for category management screens in Animetail design language.
 *
 * Includes:
 * 1. Hero banner with counts and status indicators.
 * 2. 2x4 Quick Preset bar (8 items) for instant library separation and category creation.
 */
@Composable
fun CategoryHeaderCard(
    totalCount: Int,
    activeCount: Int,
    hiddenCount: Int,
    modifier: Modifier = Modifier,
    isAnime: Boolean = true,
    existingCategories: List<String> = emptyList(),
    onAddPreset: ((String) -> Unit)? = null,
) {
    val gradient = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
        ),
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DS.Spacing.md),
    ) {
        // Main Hero Banner
        Surface(
            shape = DS.radiusHero,
            color = Color.Transparent,
            tonalElevation = DS.Spacing.xxs,
            modifier = Modifier
                .fillMaxWidth()
                .appearanceSurface(
                    shape = DS.radiusHero,
                    containerColor = Color.Transparent,
                    accentTint = MaterialTheme.colorScheme.primary,
                    borderColor = DS.Surface.outline(),
                    borderWidth = DS.strokeNone,
                    shadowElevation = DS.elevationNone,
                ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(DS.radiusHero)
                    .background(gradient)
                    .padding(DS.Spacing.lg),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(DS.Spacing.fabLabelGap)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DS.Spacing.fabLabelGap),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(DS.Size.compactIconContainer)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FolderCopy,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(DS.Spacing.xl),
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isAnime) "Anime Categories" else "Manga Categories",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = "Drag handles to reorder tabs. Tap eye to hide/unhide.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                fontSize = DS.TypeScale.dense,
                            )
                        }
                    }

                    // Count Badges
                    Row(horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm)) {
                        CategoryBadge(label = "$totalCount Total", color = MaterialTheme.colorScheme.primary)
                        CategoryBadge(label = "$activeCount Active", color = MaterialTheme.colorScheme.tertiary)
                        if (hiddenCount > 0) {
                            CategoryBadge(label = "$hiddenCount Hidden", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Comfortable 2x4 Quick Separation Bar styled in Animetail M3 Expressive design.
 * Offers 8 preloaded separation options organized in 2 balanced rows of 4 pills.
 */
@Composable
fun Category2x4PresetBar(
    isAnime: Boolean,
    existingCategories: List<String>,
    onAddPreset: ((String) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    val row1 = if (isAnime) {
        listOf("TV Series", "Movies", "OVA / ONA", "Hentai (18+)")
    } else {
        listOf("Manhwa", "Manga", "Manhua", "Webtoons")
    }

    val row2 = if (isAnime) {
        listOf("Shonen", "Romance", "Watching", "Completed")
    } else {
        listOf("Doujinshi", "Light Novels", "Reading", "Completed")
    }

    Surface(
        shape = DS.radiusBento,
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = DS.elevationSubtle,
        modifier = modifier.appearanceSurface(
            shape = DS.radiusBento,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            accentTint = MaterialTheme.colorScheme.primary,
            borderColor = DS.Surface.outline(),
            borderWidth = DS.strokeHairline,
            shadowElevation = DS.elevationNone,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DS.Spacing.fabLabelGap, vertical = DS.Spacing.md),
            verticalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DS.Spacing.compact),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(DS.Size.categoryHeaderLeadingIcon),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Quick Separation Presets",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Text(
                    text = "Tap to add",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    fontSize = DS.TypeScale.categoryMetadata,
                )
            }

            // Row 1 of 4
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(DS.Spacing.compact),
            ) {
                row1.forEach { preset ->
                    val isAdded = existingCategories.any { it.equals(preset, ignoreCase = true) }
                    Category2x4Tile(
                        label = preset,
                        isAdded = isAdded,
                        onClick = {
                            if (isAdded) {
                                context.toast("'$preset' is already in your categories")
                            } else if (onAddPreset != null) {
                                onAddPreset.invoke(preset)
                                context.toast("Added '$preset'")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }

            // Row 2 of 4
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(DS.Spacing.compact),
            ) {
                row2.forEach { preset ->
                    val isAdded = existingCategories.any { it.equals(preset, ignoreCase = true) }
                    Category2x4Tile(
                        label = preset,
                        isAdded = isAdded,
                        onClick = {
                            if (isAdded) {
                                context.toast("'$preset' is already in your categories")
                            } else if (onAddPreset != null) {
                                onAddPreset.invoke(preset)
                                context.toast("Added '$preset'")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }
        }
    }
}

/**
 * An individual tile in the 2x4 category preset bar.
 */
@Composable
private fun Category2x4Tile(
    label: String,
    isAdded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor = if (isAdded) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }

    val contentColor = if (isAdded) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Surface(
        shape = DS.radiusMedium,
        color = containerColor,
        contentColor = contentColor,
        onClick = onClick,
        modifier = modifier.heightIn(min = DS.Size.touchTarget),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = DS.Spacing.compact, vertical = DS.Spacing.categoryChipVertical),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = if (isAdded) Icons.Filled.Check else Icons.Outlined.Add,
                    contentDescription = null,
                    tint = if (isAdded) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.80f)
                    },
                    modifier = Modifier.size(DS.Size.categoryHeaderSmallIcon),
                )
                Spacer(modifier = Modifier.height(DS.Spacing.xxs))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = DS.TypeScale.categoryMetadata,
                    lineHeight = DS.TypeScale.compact,
                    fontWeight = if (isAdded) FontWeight.Bold else FontWeight.Medium,
                    color = contentColor,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CategoryBadge(
    label: String,
    color: Color,
) {
    Surface(
        shape = DS.radiusMedium,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = DS.Spacing.sm, vertical = DS.Spacing.xs),
        )
    }
}

/**
 * Empty Categories card with create button.
 */
@Composable
fun EmptyCategoryCard(
    onCreateClick: () -> Unit,
    modifier: Modifier = Modifier,
    onPreloadDefaults: (() -> Unit)? = null,
) {
    Surface(
        shape = DS.radiusBento,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = DS.elevationSubtle,
        modifier = modifier
            .fillMaxWidth()
            .appearanceSurface(
                shape = DS.radiusBento,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                accentTint = MaterialTheme.colorScheme.primary,
                borderColor = DS.Surface.outline(),
                borderWidth = DS.strokeHairline,
                shadowElevation = DS.elevationNone,
            )
            .padding(DS.Spacing.xxl),
    ) {
        Column(
            modifier = Modifier.padding(DS.Spacing.categoryHeaderContentInset),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DS.Spacing.playerHudHorizontal),
        ) {
            Box(
                modifier = Modifier
                    .size(DS.Size.categoryHeaderArtwork)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.FolderCopy,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(DS.Spacing.xxxl),
                )
            }

            Text(
                text = "No Categories Yet",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
                text = "Organize your library with separated tabs like 'TV Series', 'Movies', 'Hentai', 'Manhwa', or 'Currently Watching'.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = DS.TypeScale.supporting,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(DS.Spacing.fabLabelGap, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
            ) {
                Button(
                    onClick = onCreateClick,
                    shape = DS.radiusCard,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(DS.Size.iconSmallPlus),
                    )
                    Spacer(modifier = Modifier.width(DS.Spacing.sm))
                    Text("Create Category")
                }

                if (onPreloadDefaults != null) {
                    FilledTonalButton(
                        onClick = onPreloadDefaults,
                        shape = DS.radiusCard,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(DS.Size.iconSmallPlus),
                        )
                        Spacer(modifier = Modifier.width(DS.Spacing.compact))
                        Text("Preload Presets")
                    }
                }
            }
        }
    }
}
