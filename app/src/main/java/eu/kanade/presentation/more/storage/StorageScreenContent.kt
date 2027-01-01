package eu.kanade.presentation.more.storage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.IconButton
import tachiyomi.presentation.core.components.material.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.design.DS
import eu.kanade.tachiyomi.util.toSize
import tachiyomi.domain.category.model.Category
import tachiyomi.presentation.core.screens.LoadingScreen

@Composable
fun StorageScreenContent(
    state: StorageScreenState,
    isManga: Boolean,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues,
    onCategorySelected: (Category) -> Unit,
    onDelete: (Long) -> Unit,
) {
    when (state) {
        is StorageScreenState.Loading -> LoadingScreen(modifier)
        is StorageScreenState.Success -> {
            var searchQuery by remember { mutableStateOf("") }
            val filteredItems = remember(state.items, searchQuery) {
                if (searchQuery.isBlank()) state.items
                else state.items.filter { it.title.contains(searchQuery.trim(), ignoreCase = true) }
            }
            val totalSize = remember(state.items) { state.items.sumOf { it.size } }
            val totalEntries = remember(state.items) { state.items.sumOf { it.entriesCount } }

            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = DS.Spacing.lg,
                    end = DS.Spacing.lg,
                    top = contentPadding.calculateTopPadding() + 8.dp,
                    bottom = contentPadding.calculateBottomPadding() + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(key = "storage_category") {
                    SelectStorageCategory(
                        selectedCategory = state.selectedCategory,
                        categories = state.categories,
                        onCategorySelected = onCategorySelected,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                item(key = "storage_summary") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = DS.radiusBento,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        tonalElevation = 1.dp,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(DS.Spacing.lg),
                            horizontalArrangement = Arrangement.spacedBy(DS.Spacing.lg),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CumulativeStorage(
                                items = state.items,
                                modifier = Modifier.width(112.dp),
                                borderWidth = 12f,
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
                            ) {
                                Text(
                                    text = "STORAGE USED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = totalSize.toSize(),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${state.items.size} series · $totalEntries ${if (isManga) "chapters" else "episodes"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = if (state.items.isEmpty()) "Nothing stored in this category"
                                    else "Largest downloads appear first",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }

                item(key = "storage_search") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Search downloaded series") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                modifier = Modifier.size(DS.Size.iconMedium),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Clear search",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = DS.radiusPill,
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                            cursorColor = MaterialTheme.colorScheme.primary,
                        ),
                    )
                }

                item(key = "storage_list_heading") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = DS.Spacing.xxs),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Downloaded ${if (isManga) "manga" else "anime"}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "${filteredItems.size} items",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (filteredItems.isEmpty()) {
                    item(key = "storage_empty") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = DS.radiusBento,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = DS.Spacing.xl, vertical = DS.Spacing.xxxl),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (searchQuery.isNotBlank()) {
                                        "No downloads match “$searchQuery”"
                                    } else {
                                        "No downloaded items in this category"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(items = filteredItems, key = { it.id }) { item ->
                        StorageItem(
                            item = item,
                            isManga = isManga,
                            onDelete = onDelete,
                        )
                    }
                }
            }
        }
    }
}
