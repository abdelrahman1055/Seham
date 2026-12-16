package com.sihamalislam.quran.features.adhkar.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sihamalislam.quran.core.design.i18n.LocalAppStrings
import com.sihamalislam.quran.core.design.theme.LocalSihamExtendedColors
import com.sihamalislam.quran.core.design.theme.SihamPalette
import com.sihamalislam.quran.features.adhkar.domain.model.AdhkarCategoryType
import com.sihamalislam.quran.features.adhkar.domain.model.DhikrItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdhkarScreen(
    viewModel: AdhkarViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val extended = LocalSihamExtendedColors.current
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    val isViewingCategory = state.selectedCategory != null || state.showOnlyFavorites || state.searchQuery.isNotBlank()

    BackHandler(enabled = isViewingCategory) {
        if (state.searchQuery.isNotBlank()) {
            viewModel.setSearchQuery("")
        } else {
            viewModel.selectCategory(null)
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("adhkar_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when {
                            state.searchQuery.isNotBlank() -> strings.adhkarSearchTitle
                            state.showOnlyFavorites -> strings.adhkarFavoritesTitle
                            state.selectedCategory != null -> strings.adhkarCategoryTitle(state.selectedCategory!!)
                            else -> strings.adhkarTitle
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (isViewingCategory) {
                                if (state.searchQuery.isNotBlank()) {
                                    viewModel.setSearchQuery("")
                                } else {
                                    viewModel.selectCategory(null)
                                }
                            } else {
                                onNavigateBack()
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("adhkar_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.backContentDesc
                        )
                    }
                },
                actions = {
                    if (state.selectedCategory != null) {
                        IconButton(
                            onClick = {
                                viewModel.resetCategory(state.selectedCategory!!)
                                Toast.makeText(context, strings.adhkarResetCategoryToast, Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("adhkar_reset_category_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = strings.adhkarResetCategoryDesc,
                                tint = extended.goldAccent
                            )
                        }
                    } else if (!isViewingCategory && state.allAdhkar.any { it.currentCount > 0 }) {
                        IconButton(
                            onClick = {
                                viewModel.resetAllCounters()
                                Toast.makeText(context, strings.adhkarResetAllToast, Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("adhkar_reset_all_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = strings.adhkarResetAllDesc,
                                tint = extended.goldAccent
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        if (!isViewingCategory) {
            // Main Categories Overview
            AdhkarCategoriesOverview(
                state = state,
                onSelectCategory = viewModel::selectCategory,
                onToggleFavorites = viewModel::toggleFavoritesFilter,
                onSearchChanged = viewModel::setSearchQuery,
                modifier = Modifier.padding(innerPadding)
            )
        } else {
            // Category / Filtered Dhikr List
            val displayList = if (state.searchQuery.isNotBlank()) {
                state.searchResults
            } else {
                state.filteredAdhkar
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (displayList.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (state.showOnlyFavorites) strings.adhkarEmptyFavoritesMsg else strings.adhkarEmptySearchMsg,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(displayList, key = { it.id }) { item ->
                        DhikrCard(
                            item = item,
                            onIncrement = { viewModel.incrementDhikr(item.id, context) },
                            onReset = { viewModel.resetDhikr(item.id) },
                            onToggleFavorite = { viewModel.toggleFavorite(item.id) },
                            onCopy = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("dhikr", "${item.text}\n\n[${item.source}]")
                                cm.setPrimaryClip(clip)
                                Toast.makeText(context, strings.adhkarCopiedToast, Toast.LENGTH_SHORT).show()
                            },
                            onShare = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "${item.text}\n\n${item.fadl}\n[${item.source}]")
                                }
                                context.startActivity(Intent.createChooser(intent, strings.adhkarShareChooserTitle))
                            }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(24.dp)) }
                }
            }
        }
    }
}

@Composable
private fun AdhkarCategoriesOverview(
    state: AdhkarUiState,
    onSelectCategory: (AdhkarCategoryType) -> Unit,
    onToggleFavorites: () -> Unit,
    onSearchChanged: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalSihamExtendedColors.current
    val strings = LocalAppStrings.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Search Bar & Filter Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchChanged,
                placeholder = { Text(strings.adhkarSearchPlaceholder) },
                leadingIcon = {
                    Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchChanged("") },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(imageVector = Icons.Rounded.Close, contentDescription = strings.clearContentDesc)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("adhkar_search_field")
            )

            FilterChip(
                selected = state.showOnlyFavorites,
                onClick = onToggleFavorites,
                label = { Text(strings.adhkarFavoritesChip) },
                leadingIcon = {
                    Icon(
                        imageVector = if (state.showOnlyFavorites) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                shape = RoundedCornerShape(12.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = extended.goldAccent.copy(alpha = 0.2f),
                    selectedLabelColor = extended.goldAccent
                ),
                modifier = Modifier.testTag("adhkar_favs_chip")
            )
        }

        // Categories List
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(AdhkarCategoryType.entries) { cat ->
                val itemsInCat = state.allAdhkar.filter { it.categoryType == cat }
                val completedCount = itemsInCat.count { it.isCompleted }
                val totalCount = itemsInCat.size

                val icon = when (cat) {
                    AdhkarCategoryType.MORNING -> Icons.Rounded.WbSunny
                    AdhkarCategoryType.EVENING -> Icons.Rounded.WbTwilight
                    AdhkarCategoryType.AFTER_PRAYER -> Icons.Rounded.Check
                    AdhkarCategoryType.SLEEP -> Icons.Rounded.NightsStay
                    AdhkarCategoryType.WAKING -> Icons.Rounded.WbSunny
                    AdhkarCategoryType.MISC -> Icons.Rounded.Bookmark
                }

                CategoryCardItem(
                    title = strings.adhkarCategoryTitle(cat),
                    subtitle = strings.adhkarCategorySubtitle(cat),
                    icon = icon,
                    completed = completedCount,
                    total = totalCount,
                    onClick = { onSelectCategory(cat) },
                    testTag = "adhkar_cat_${cat.key}"
                )
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun CategoryCardItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    completed: Int,
    total: Int,
    onClick: () -> Unit,
    testTag: String
) {
    val extended = LocalSihamExtendedColors.current
    val progress = if (total > 0) completed.toFloat() / total.toFloat() else 0f
    val isAllDone = completed == total && total > 0

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (isAllDone) extended.goldAccent.copy(alpha = 0.2f) else SihamPalette.PrimaryEmerald.copy(alpha = 0.15f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isAllDone) extended.goldAccent else SihamPalette.PrimaryEmerald,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isAllDone) extended.goldAccent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "$completed / $total",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isAllDone) extended.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (isAllDone) extended.goldAccent else SihamPalette.PrimaryEmerald,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}

@Composable
private fun DhikrCard(
    item: DhikrItem,
    onIncrement: () -> Unit,
    onReset: () -> Unit,
    onToggleFavorite: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    val extended = LocalSihamExtendedColors.current
    val strings = LocalAppStrings.current
    val isDone = item.isCompleted

    val cardBorderColor by animateColorAsState(
        targetValue = if (isDone) extended.goldAccent else extended.ornamentBorder.copy(alpha = 0.6f),
        label = "dhikr_border"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dhikr_card_${item.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, cardBorderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Main Arabic Dhikr Text
            Text(
                text = item.text,
                style = MaterialTheme.typography.titleLarge.copy(
                    lineHeight = 36.sp,
                    fontSize = 20.sp
                ),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            )

            // Fadl & Source Section
            if (item.fadl.isNotBlank() || item.source.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (item.fadl.isNotBlank()) {
                            Text(
                                text = "${strings.adhkarFadlPrefix} ${item.fadl}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = extended.goldAccent
                            )
                        }
                        if (item.source.isNotBlank()) {
                            Text(
                                text = "${strings.adhkarSourcePrefix} ${item.source}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Interactive Counter & Action Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Secondary Tools: Copy, Share, Favorite, Reset
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (item.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = strings.adhkarFavoriteDesc,
                            tint = if (item.isFavorite) Color.Red else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = strings.adhkarCopyDesc,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(
                        onClick = onShare,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = strings.adhkarShareDesc,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    if (item.currentCount > 0) {
                        IconButton(
                            onClick = onReset,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = strings.adhkarResetItemDesc,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Tactile Tap Counter Button
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !isDone, onClick = onIncrement)
                        .testTag("dhikr_tap_btn_${item.id}"),
                    color = if (isDone) extended.goldAccent else SihamPalette.PrimaryEmerald,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isDone) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = strings.adhkarDoneBadge,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.TouchApp,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${item.currentCount} / ${item.targetCount}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}
