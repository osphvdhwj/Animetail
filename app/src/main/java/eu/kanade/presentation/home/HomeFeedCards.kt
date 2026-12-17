package eu.kanade.presentation.home

import eu.kanade.presentation.design.appearanceSurface
import androidx.compose.foundation.BorderStroke
import tachiyomi.presentation.core.design.bouncyClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.design.DS
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * Insignia visual (Badge) que identifica el tipo de formato en las portadas.
 */
@Composable
fun MediaFormatBadge(
    mediaType: MediaType,
    modifier: Modifier = Modifier,
    extraText: String? = null,
) {
    val badgeLabel = extraText ?: mediaType.getLabel().uppercase()
    Surface(
        modifier = modifier.clip(DS.radiusSmall),
        shape = DS.radiusSmall,
        color = mediaType.color.copy(alpha = 0.95f),
        contentColor = Color.White,
        shadowElevation = DS.elevationLow,
        border = BorderStroke(DS.strokeHairline, Color.White.copy(alpha = 0.25f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = DS.Spacing.compact, vertical = DS.Spacing.xxs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
        ) {
            Icon(
                imageVector = mediaType.icon,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = Color.White,
            )
            Text(
                text = badgeLabel,
                color = Color.White,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = DS.TypeScale.badge,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                ),
            )
        }
    }
}

/**
 * Insignia de calificación de estrellas.
 */
@Composable
fun RatingBadge(
    rating: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = DS.radiusSmall,
        color = Color(0xCC1A1A1A), // Fondo oscuro semitransparente
        contentColor = Color.White,
        border = BorderStroke(DS.strokeHairline, Color.White.copy(alpha = 0.20f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = DS.Spacing.xs, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DS.Spacing.xxs),
        ) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = Color(0xFFFFC107), // Color dorado
                modifier = Modifier.size(10.dp),
            )
            Text(
                text = rating,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = DS.TypeScale.micro),
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/**
 * Tarjeta de Póster vertical con ratio 2:3 y badge de formato.
 */
@Composable
fun MediaPosterCard(
    item: HomeItemData,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(115.dp)
            .appearanceSurface(
                shape = DS.radiusCard,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            accentTint = MaterialTheme.colorScheme.primary,
            borderColor = DS.Surface.outline(),
            borderWidth = 0.dp,
            shadowElevation = DS.elevationNone,
            )
            .clip(DS.radiusCard)
            .bouncyClickable(onClick = onClick)
            .padding(bottom = 4.dp),
    ) {
        Surface(
            modifier = Modifier
                .width(115.dp)
                .aspectRatio(2f / 3f)
                .clip(DS.radiusCard),
            shape = DS.radiusCard,
            tonalElevation = 1.dp,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                eu.kanade.presentation.entries.components.ItemCover.Book(
                    data = item.coverData ?: item.coverUrl,
                    contentDescription = item.title,
                    modifier = Modifier.fillMaxSize(),
                )

                // Clean rating badge in the bottom right corner (redundant top-left format badge stripped)
                if (item.rating.isNotBlank()) {
                    RatingBadge(
                        rating = item.rating,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(DS.Spacing.compact))

        Text(
            text = item.title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        Text(
            text = item.subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Tarjeta mejorada para "Continuar viendo y leyendo" con progreso e información del episodio/capítulo.
 */
@Composable
fun ContinueWatchingReadingCard(
    title: String,
    subtitle: String,
    coverUrl: String? = null,
    coverData: Any? = null,
    mediaType: MediaType,
    progress: Float,
    remainingInfo: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .width(200.dp)
            .appearanceSurface(
                shape = DS.radiusCard,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                accentTint = MaterialTheme.colorScheme.primary,
                borderColor = DS.Surface.outline(),
                borderWidth = DS.strokeHairline,
            )
            .bouncyClickable(onClick = onClick),
        shape = DS.radiusCard,
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent,
        accentTint = MaterialTheme.colorScheme.primary,
        borderColor = DS.Surface.outline(),
        borderWidth = 0.dp,
        shadowElevation = DS.elevationNone,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = DS.elevationSubtle),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)),
            ) {
                eu.kanade.presentation.entries.components.ItemCover.Book(
                    data = coverData ?: coverUrl,
                    contentDescription = title,
                    modifier = Modifier.fillMaxSize(),
                )

                // Overlay gradiente en la parte inferior de la imagen
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)),
                                startY = 50f,
                            ),
                        ),
                )

                // Botón de reproducción flotante centrado (insignia redundante de esquina eliminada)
                Surface(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(38.dp)
                        .clip(CircleShape),
                    color = Color.Black.copy(alpha = 0.65f),
                    contentColor = Color.White,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (mediaType == MediaType.MANGA) {
                                Icons.Default.Book
                            } else {
                                Icons.Default.PlayArrow
                            },
                            contentDescription = stringResource(MR.strings.action_resume),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }

                // Texto de tiempo restante / páginas
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = Color.Black.copy(alpha = 0.85f),
                ) {
                    Text(
                        text = remainingInfo,
                        color = Color.White,
                        fontSize = DS.TypeScale.dense,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = DS.Spacing.compact, vertical = 2.dp),
                    )
                }

                // Barra de progreso visual en el borde inferior del thumbnail
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .align(Alignment.BottomCenter),
                    color = mediaType.color,
                    trackColor = Color.White.copy(alpha = 0.3f),
                )
            }

            // Título y subtítulo con alto contraste y fondo sólido
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = DS.Spacing.md, vertical = DS.Spacing.sm + DS.Spacing.xxs),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(DS.Spacing.xxs))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
