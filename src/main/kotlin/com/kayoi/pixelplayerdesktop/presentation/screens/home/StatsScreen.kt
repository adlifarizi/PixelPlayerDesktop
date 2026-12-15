// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.home


import java.text.NumberFormat
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

import androidx.compose.animation.AnimatedVisibility
import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

import com.kayoi.pixelplayerdesktop.data.model.PlaybackStatsSummary
import com.kayoi.pixelplayerdesktop.data.model.Song
import com.kayoi.pixelplayerdesktop.data.model.StatsTimeRange
import com.kayoi.pixelplayerdesktop.data.model.TimelineEntry
import com.kayoi.pixelplayerdesktop.generated.resources.Res
import com.kayoi.pixelplayerdesktop.generated.resources.ic_artist
import com.kayoi.pixelplayerdesktop.generated.resources.ic_outlined_album
import com.kayoi.pixelplayerdesktop.generated.resources.ic_outlined_auto_graph
import com.kayoi.pixelplayerdesktop.generated.resources.ic_outlined_bolt
import com.kayoi.pixelplayerdesktop.generated.resources.ic_outlined_calendar_month
import com.kayoi.pixelplayerdesktop.generated.resources.ic_outlined_category
import com.kayoi.pixelplayerdesktop.generated.resources.ic_outlined_hearing
import com.kayoi.pixelplayerdesktop.generated.resources.ic_outlined_music_note
import com.kayoi.pixelplayerdesktop.generated.resources.ic_outlined_person
import com.kayoi.pixelplayerdesktop.generated.resources.ic_outlined_play_circle_outline
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_check
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_close
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_headphones
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_info
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_music_note
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_refresh
import com.kayoi.pixelplayerdesktop.presentation.components.AsyncArtworkImage
import com.kayoi.pixelplayerdesktop.presentation.viewmodel.PlayerViewModel
import com.kayoi.pixelplayerdesktop.ui.theme.ShapeCache
import com.kayoi.pixelplayerdesktop.utils.formatListeningDurationCompact
import com.kayoi.pixelplayerdesktop.ui.theme.RoundedStarShape

@Composable
internal fun StatsTimeRange.localizedLabel(): String = when (this) {
    StatsTimeRange.DAY -> stringResource(Res.string.stats_range_day)
    StatsTimeRange.WEEK -> stringResource(Res.string.stats_range_week)
    StatsTimeRange.MONTH -> stringResource(Res.string.stats_range_month)
    StatsTimeRange.YEAR -> stringResource(Res.string.stats_range_year)
    StatsTimeRange.ALL -> stringResource(Res.string.stats_range_all)
}

enum class TimelineMetric(val displayNameRes: StringResource, val descriptionRes: StringResource) {
    ListeningTime(Res.string.stats_metric_time, Res.string.stats_metric_time_desc),
    PlayCount(Res.string.stats_metric_plays, Res.string.stats_metric_plays_desc)
}

@Composable
fun StatsScreen(
    viewModel: PlayerViewModel,
    songs: List<Song>,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val statsHolder = viewModel.statsStateHolder
    val selectedRange by statsHolder.selectedRange.collectAsState()
    val summary by statsHolder.currentSummary.collectAsState()

    val colors = MaterialTheme.colorScheme
    val lazyListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val isScrolled by remember {
        derivedStateOf { lazyListState.firstVisibleItemIndex > 0 || lazyListState.firstVisibleItemScrollOffset > 4 }
    }

    var selectedTimelineMetric by remember { mutableStateOf(TimelineMetric.ListeningTime) }
    var selectedRotation by remember { mutableStateOf(RotationDimension.Tracks) }
    var isRefreshing by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
    ) {
        val screenWidth = maxWidth
        val isVeryCompact = screenWidth < 460.dp
        val isCompact = screenWidth < 600.dp
        val horizontalPadding = if (isVeryCompact) 16.dp else 24.dp

        Column(modifier = Modifier.fillMaxSize()) {
            val refreshRotation by animateFloatAsState(
                targetValue = if (isRefreshing) 360f else 0f,
                animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
                label = "statsTopBarRefreshRotation"
            )

            val currentSummary = summary
            LazyColumn(
                state = lazyListState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = horizontalPadding,
                    end = horizontalPadding,
                    bottom = 40.dp
                ),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                item(key = "stats_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 20.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(Res.string.home_stats_title),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 32.sp
                            ),
                            color = colors.onSurface
                        )

                        FilledTonalIconButton(
                            onClick = {
                                if (!isRefreshing) {
                                    coroutineScope.launch {
                                        isRefreshing = true
                                        statsHolder.refreshStats()
                                        delay(500)
                                        isRefreshing = false
                                    }
                                }
                            },
                            enabled = !isRefreshing,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = colors.surfaceContainerLow,
                                contentColor = colors.onSurface
                            ),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_rounded_refresh),
                                contentDescription = stringResource(Res.string.stats_refresh_cd),
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer { rotationZ = refreshRotation }
                            )
                        }
                    }
                }

                item(key = "stats_range_tabs") {
                    RangeTabsHeader(
                        ranges = StatsTimeRange.entries,
                        selected = selectedRange,
                        onRangeSelected = { statsHolder.selectRange(it) },
                        horizontalPadding = 0.dp
                    )
                }

                if (currentSummary == null || !currentSummary.hasListeningActivity()) {
                    item(key = "stats_empty") {
                        StatsEmptyState(
                            range = selectedRange,
                            modifier = Modifier
                                .fillParentMaxHeight(0.7f)
                                .fillMaxWidth()
                        )
                    }
                } else {
                    item(key = "hero_section") {
                        StatsHeroSection(summary = currentSummary)
                    }

                    item(key = "listening_timeline") {
                        ListeningTimelineSection(
                            summary = currentSummary,
                            selectedMetric = selectedTimelineMetric,
                            onMetricSelected = { selectedTimelineMetric = it }
                        )
                    }

                    item(key = "heavy_rotation") {
                        HeavyRotationSection(
                            summary = currentSummary,
                            selected = selectedRotation,
                            onSelected = { selectedRotation = it },
                            songs = songs,
                            onPlaySong = { songId ->
                                val song = songs.firstOrNull { it.id == songId }
                                if (song != null) {
                                    viewModel.playSong(song)
                                }
                            }
                        )
                    }

                    item(key = "listening_habits") {
                        ListeningHabitsGrid(summary = currentSummary)
                    }

                    item(key = "listening_variety") {
                        ListeningVarietyCard(summary = currentSummary)
                    }
                }
            }
        }
    }
}


@Composable
private fun RangeTabsHeader(
    ranges: List<StatsTimeRange>,
    selected: StatsTimeRange,
    onRangeSelected: (StatsTimeRange) -> Unit,
    horizontalPadding: Dp,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .padding(horizontal = horizontalPadding, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ranges.forEach { range ->
            val isSelected = range == selected
            val containerColor by animateColorAsState(
                targetValue = if (isSelected) colors.primary else colors.surfaceContainerLowest,
                animationSpec = tween(durationMillis = 180),
                label = "rangeTabBg"
            )
            val contentColor by animateColorAsState(
                targetValue = if (isSelected) colors.onPrimary else colors.onSurfaceVariant,
                animationSpec = tween(durationMillis = 180),
                label = "rangeTabContent"
            )

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(containerColor)
                    .clickable { onRangeSelected(range) }
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = range.localizedLabel(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = contentColor
                )
            }
        }
    }
}

@Composable
private fun StatsHeroSection(
    summary: PlaybackStatsSummary,
    modifier: Modifier = Modifier
) {
    val listeningFooter = if (summary.range == StatsTimeRange.DAY) {
        val count = summary.totalSessions
        if (count == 1) stringResource(Res.string.stats_session_count_one) else stringResource(Res.string.stats_session_count_other, count)
    } else {
        stringResource(Res.string.stats_hero_per_day, formatListeningDurationCompact(summary.averageDailyDurationMs))
    }
    val playsValue = NumberFormat.getIntegerInstance().format(summary.totalPlayCount)
    val tracksFooter = if (summary.uniqueSongs == 1) stringResource(Res.string.stats_track_count_one) else stringResource(Res.string.stats_track_count_other, summary.uniqueSongs)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HeroVitalCard(
            label = stringResource(Res.string.stats_hero_listening),
            value = formatListeningDurationCompact(summary.totalDurationMs),
            footer = listeningFooter,
            icon = Res.drawable.ic_rounded_headphones,
            iconShape = RoundedStarShape(sides = 8, curve = 0.1, rotation = 0f),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            accentColor = MaterialTheme.colorScheme.primary,
            onAccentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.weight(1f)
        )

        HeroVitalCard(
            label = stringResource(Res.string.stats_hero_plays),
            value = playsValue,
            footer = tracksFooter,
            icon = Res.drawable.ic_rounded_music_note,
            iconShape = ShapeCache.ExpressiveAvatar,
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            accentColor = MaterialTheme.colorScheme.tertiary,
            onAccentColor = MaterialTheme.colorScheme.onTertiary,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun HeroVitalCard(
    label: String,
    value: String,
    footer: String,
    icon: DrawableResource,
    iconShape: Shape,
    containerColor: Color,
    contentColor: Color,
    accentColor: Color,
    onAccentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(26.dp))
            .background(containerColor)
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(iconShape)
                    .background(accentColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = onAccentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = contentColor.copy(alpha = 0.86f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(18.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            contentAlignment = Alignment.BottomStart
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 38.sp,
                    lineHeight = 42.sp,
                    letterSpacing = (-0.5).sp,
                    fontWeight = FontWeight.Bold
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = footer,
            modifier = Modifier
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

