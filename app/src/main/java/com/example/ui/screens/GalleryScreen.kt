package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.ImageSearch
import androidx.compose.material.icons.outlined.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.ALL_CATEGORIES
import com.example.data.GalleryFilter
import com.example.data.GalleryItem
import com.example.data.MediaUtils
import com.example.data.UiLanguage
import com.example.data.localizeCategory
import com.example.ui.GalleryUiState
import com.example.ui.components.BrandHeaderBar
import com.example.ui.components.FilterChipPill
import com.example.ui.components.MasonryPromptCard
import com.example.ui.components.SearchPromptBar
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.FireOrange
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnOrange
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun GalleryScreen(
    uiState: GalleryUiState,
    columnCount: Int,
    videosOnlyMode: Boolean,
    onToggleLanguage: () -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectFilter: (GalleryFilter) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onOpenDetail: (GalleryItem) -> Unit,
    onCopyPrompt: (GalleryItem) -> Unit,
    onToggleLike: (GalleryItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val items = if (videosOnlyMode) uiState.publicVideos else uiState.filteredPublicItems
    val showHero = !videosOnlyMode && uiState.searchQuery.isBlank() && uiState.selectedCategory == null && uiState.featuredItem != null

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        BrandHeaderBar(
            language = uiState.language,
            onToggleLanguage = onToggleLanguage
        )

        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(columnCount),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalItemSpacing = 10.dp,
            modifier = Modifier
                .fillMaxSize()
                .testTag(if (videosOnlyMode) "videos_grid" else "gallery_grid")
        ) {
            item(span = StaggeredGridItemSpan.FullLine) {
                SearchPromptBar(
                    query = uiState.searchQuery,
                    onQueryChange = onSearchChange,
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                )
            }

            if (showHero) {
                item(span = StaggeredGridItemSpan.FullLine) {
                    val featured = uiState.featuredItem!!
                    FeaturedSpotlightCard(
                        item = featured,
                        language = uiState.language,
                        onOpenDetail = { onOpenDetail(featured) },
                        onCopyPrompt = { onCopyPrompt(featured) },
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                }
            }

            if (!videosOnlyMode) {
                item(span = StaggeredGridItemSpan.FullLine) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            FilterChipPill(
                                label = strings.filterLatest,
                                selected = uiState.selectedFilter == GalleryFilter.LATEST,
                                onClick = { onSelectFilter(GalleryFilter.LATEST) },
                                testTag = "filter_latest"
                            )
                        }
                        item {
                            FilterChipPill(
                                label = strings.filterAll,
                                selected = uiState.selectedFilter == GalleryFilter.ALL,
                                onClick = { onSelectFilter(GalleryFilter.ALL) },
                                testTag = "filter_all"
                            )
                        }
                        item {
                            FilterChipPill(
                                label = strings.filterPhotos,
                                selected = uiState.selectedFilter == GalleryFilter.PHOTOS,
                                onClick = { onSelectFilter(GalleryFilter.PHOTOS) },
                                testTag = "filter_photos"
                            )
                        }
                        item {
                            FilterChipPill(
                                label = strings.filterVideos,
                                selected = uiState.selectedFilter == GalleryFilter.VIDEOS,
                                onClick = { onSelectFilter(GalleryFilter.VIDEOS) },
                                testTag = "filter_videos"
                            )
                        }
                    }
                }

                item(span = StaggeredGridItemSpan.FullLine) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(ALL_CATEGORIES) { category ->
                            FilterChipPill(
                                label = localizeCategory(category, strings),
                                selected = uiState.selectedCategory == category,
                                onClick = { onSelectCategory(category) },
                                testTag = "category_${category.lowercase()}"
                            )
                        }
                    }
                }
            } else {
                item(span = StaggeredGridItemSpan.FullLine) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = FireOrange,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "${strings.navVideos} • ${items.size}",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                }
            }

            if (items.isEmpty()) {
                item(span = StaggeredGridItemSpan.FullLine) {
                    EmptyStatePanel(
                        isVideo = videosOnlyMode,
                        title = if (videosOnlyMode) strings.emptyVideosTitle else strings.emptyGalleryTitle,
                        subtitle = if (videosOnlyMode) strings.emptyVideosSubtitle else strings.emptyGallerySubtitle
                    )
                }
            } else {
                items(items = items, key = { it.id }) { item ->
                    MasonryPromptCard(
                        item = item,
                        language = uiState.language,
                        isLiked = uiState.likedIds.contains(item.id),
                        onCardClick = { onOpenDetail(item) },
                        onCopyPrompt = { onCopyPrompt(item) },
                        onToggleLike = { onToggleLike(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FeaturedSpotlightCard(
    item: GalleryItem,
    language: UiLanguage,
    onOpenDetail: () -> Unit,
    onCopyPrompt: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val thumbSource = item.effectiveThumbnail()
    val model = MediaUtils.resolveCoilModel(context, thumbSource)
    val previewPainter = if (LocalInspectionMode.current && thumbSource.startsWith("res:")) {
        val resId = MediaUtils.resolveDrawableResId(context, thumbSource)
        if (resId != 0) painterResource(resId) else null
    } else null

    Surface(
        onClick = onOpenDetail,
        shape = RoundedCornerShape(24.dp),
        color = CharcoalElevated,
        border = BorderStroke(1.dp, FireOrange.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .height(230.dp)
            .testTag("featured_hero_card")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (model != null) {
                AsyncImage(
                    model = model,
                    contentDescription = item.localizedTitle(language),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                ObsidianBg.copy(alpha = 0.92f),
                                ObsidianBg.copy(alpha = 0.62f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(0.76f)
                    .padding(18.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = FireOrange
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = OnOrange,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = strings.featuredBadge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = OnOrange
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = item.localizedTitle(language),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = strings.heroSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onCopyPrompt,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FireOrange,
                        contentColor = OnOrange
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("hero_copy_prompt_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.copyPrompt,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ObsidianBg.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, CharcoalBorder),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(14.dp)
            ) {
                Text(
                    text = item.aiModel,
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberGlow,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyStatePanel(
    isVideo: Boolean,
    title: String,
    subtitle: String
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = CharcoalElevated,
        border = BorderStroke(1.dp, CharcoalBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = if (isVideo) Icons.Outlined.VideocamOff else Icons.Outlined.ImageSearch,
                contentDescription = null,
                tint = FireOrange,
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextTertiary,
                textAlign = TextAlign.Center
            )
        }
    }
}
