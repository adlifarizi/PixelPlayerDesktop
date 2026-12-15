// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.home


import java.text.NumberFormat
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

import androidx.compose.animation.AnimatedVisibility
import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.pluralStringResource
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
internal fun ListeningTimelineSection(
    summary: PlaybackStatsSummary,
    selectedMetric: TimelineMetric,
    onMetricSelected: (TimelineMetric) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val range = summary.range
    val timeline = summary.timeline
    var showInfoBanner by remember { mutableStateOf(false) }

    val totalValue = remember(timeline, selectedMetric) {
        when (selectedMetric) {
            TimelineMetric.ListeningTime -> timeline.sumOf { it.totalDurationMs }
            TimelineMetric.PlayCount -> timeline.sumOf { it.playCount.toLong() }
        }
    }

    val peakIndex = remember(timeline, selectedMetric) {
        if (timeline.isEmpty()) 0
        else {
            val maxVal = when (selectedMetric) {
                TimelineMetric.ListeningTime -> timeline.maxOfOrNull { it.totalDurationMs } ?: 0L
                TimelineMetric.PlayCount -> timeline.maxOfOrNull { it.playCount.toLong() } ?: 0L
            }
            if (maxVal > 0L) {
                timeline.indexOfFirst {
                    val v = when (selectedMetric) {
                        TimelineMetric.ListeningTime -> it.totalDurationMs
                        TimelineMetric.PlayCount -> it.playCount.toLong()
                    }
                    v == maxVal
                }.coerceAtLeast(0)
            } else 0
        }
    }

    var selectedEntryIndex by remember(timeline, selectedMetric, peakIndex) { mutableStateOf(peakIndex) }

    val activeEntry = timeline.getOrNull(selectedEntryIndex) ?: timeline.getOrNull(peakIndex)
    val activeValue = when (selectedMetric) {
        TimelineMetric.ListeningTime -> activeEntry?.totalDurationMs ?: 0L
        TimelineMetric.PlayCount -> activeEntry?.playCount?.toLong() ?: 0L
    }

    val formattedActiveValue = when (selectedMetric) {
        TimelineMetric.ListeningTime -> formatListeningDurationCompact(activeValue)
        TimelineMetric.PlayCount -> pluralStringResource(Res.plurals.stats_play_count, activeValue.toInt(), activeValue.toInt())
    }

    val percentOfTotal = if (totalValue > 0L) {
        ((activeValue.toDouble() / totalValue.toDouble()) * 100).roundToInt()
    } else 0

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = getRhythmTitle(range),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface
            )

            IconButton(
                onClick = { showInfoBanner = !showInfoBanner },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_rounded_info),
                    contentDescription = stringResource(Res.string.stats_rhythm_info_cd),
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = showInfoBanner,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.surfaceContainerHighest.copy(alpha = 0.65f))
                    .padding(start = 18.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = getRhythmDescription(range),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurface.copy(alpha = 0.9f),
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = { showInfoBanner = false },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_rounded_close),
                        contentDescription = stringResource(Res.string.action_close),
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.surfaceContainerHighest.copy(alpha = 0.5f))
                        .padding(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TimelineMetric.entries.forEach { metric ->
                            val isSelected = metric == selectedMetric
                            val pillBackground by animateColorAsState(
                                targetValue = if (isSelected) colors.primary else Color.Transparent,
                                label = "metricPillBg"
                            )
                            val pillTextColor by animateColorAsState(
                                targetValue = if (isSelected) colors.onPrimary else colors.onSurfaceVariant,
                                label = "metricPillText"
                            )

                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(pillBackground)
                                    .clickable { onMetricSelected(metric) }
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(metric.displayNameRes),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = pillTextColor
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formattedActiveValue,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp
                        ),
                        color = colors.onSurface
                    )

                    Text(
                        text = stringResource(Res.string.stats_percent_of_total, percentOfTotal),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurfaceVariant
                    )
                }

                TimelineBarChart(
                    entries = timeline,
                    metric = selectedMetric,
                    selectedIndex = selectedEntryIndex,
                    peakIndex = peakIndex,
                    onSelectIndex = { selectedEntryIndex = it }
                )
            }
        }
    }
}

@Composable
private fun TimelineBarChart(
    entries: List<TimelineEntry>,
    metric: TimelineMetric,
    selectedIndex: Int,
    peakIndex: Int,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (entries.isEmpty()) return

    val colors = MaterialTheme.colorScheme
    val maxValue = remember(entries, metric) {
        val rawMax = when (metric) {
            TimelineMetric.ListeningTime -> entries.maxOfOrNull { it.totalDurationMs } ?: 1L
            TimelineMetric.PlayCount -> entries.maxOfOrNull { it.playCount.toLong() } ?: 1L
        }
        max(1L, rawMax)
    }

    val trackColor = colors.onSurface.copy(alpha = 0.08f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(200.dp)
            .padding(top = 10.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        entries.forEachIndexed { index, entry ->
            val currentValue = when (metric) {
                TimelineMetric.ListeningTime -> entry.totalDurationMs
                TimelineMetric.PlayCount -> entry.playCount.toLong()
            }
            val progress = if (maxValue > 0L && currentValue > 0L) {
                (currentValue.toFloat() / maxValue.toFloat()).coerceIn(0f, 1f)
            } else 0f
            val isPeak = currentValue > 0L && index == peakIndex
            val isSelected = index == selectedIndex

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    ) { onSelectIndex(index) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(min = 20.dp, max = 42.dp)
                        .fillMaxWidth(0.72f)
                        .clip(CircleShape)
                        .background(trackColor),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    val barFillColor = if (isPeak) colors.primary else colors.primary.copy(alpha = 0.40f)
                    if (progress > 0f) {
                        if (progress < 0.12f) {
                            Box(
                                modifier = Modifier
                                    .padding(bottom = 6.dp)
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(barFillColor)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(progress)
                                    .clip(CircleShape)
                                    .background(barFillColor)
                            ) {
                                if (isPeak) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .padding(top = 4.dp)
                                            .size(24.dp)
                                            .clip(RoundedStarShape(sides = 8, curve = 0.1, rotation = 0f))
                                            .background(colors.surfaceContainerLowest)
                                            .padding(2.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            painter = painterResource(Res.drawable.ic_rounded_check),
                                            contentDescription = null,
                                            tint = colors.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val displayLabel = if (entry.label.startsWith("Week ")) {
                    val weekNum = entry.label.removePrefix("Week ").toIntOrNull()
                    if (weekNum != null) stringResource(Res.string.stats_week_label, weekNum) else entry.label
                } else {
                    entry.label
                }
                Text(
                    text = displayLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.7f),
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

internal fun segmentedItemShape(
    index: Int,
    count: Int,
    outer: Dp = 22.dp,
    inner: Dp = 8.dp
): RoundedCornerShape {
    val top = if (index == 0) outer else inner
    val bottom = if (index == count - 1) outer else inner
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}


@Composable
private fun getRhythmTitle(range: StatsTimeRange): String = when (range) {
    StatsTimeRange.DAY -> stringResource(Res.string.stats_rhythm_daily)
    StatsTimeRange.WEEK -> stringResource(Res.string.stats_rhythm_weekly)
    StatsTimeRange.MONTH -> stringResource(Res.string.stats_rhythm_monthly)
    StatsTimeRange.YEAR -> stringResource(Res.string.stats_rhythm_yearly)
    StatsTimeRange.ALL -> stringResource(Res.string.stats_rhythm_all_time)
}

@Composable
private fun getGroupingSubtitle(range: StatsTimeRange): String = when (range) {
    StatsTimeRange.DAY -> stringResource(Res.string.stats_grouping_day)
    StatsTimeRange.WEEK -> stringResource(Res.string.stats_grouping_week)
    StatsTimeRange.MONTH -> stringResource(Res.string.stats_grouping_month)
    StatsTimeRange.YEAR -> stringResource(Res.string.stats_grouping_year)
    StatsTimeRange.ALL -> stringResource(Res.string.stats_grouping_all)
}

@Composable
private fun getRhythmDescription(range: StatsTimeRange): String = when (range) {
    StatsTimeRange.DAY -> stringResource(Res.string.stats_rhythm_desc_day)
    StatsTimeRange.WEEK -> stringResource(Res.string.stats_rhythm_desc_week)
    StatsTimeRange.MONTH -> stringResource(Res.string.stats_rhythm_desc_month)
    StatsTimeRange.YEAR -> stringResource(Res.string.stats_rhythm_desc_year)
    StatsTimeRange.ALL -> stringResource(Res.string.stats_rhythm_desc_all)
}

@Composable
private fun getTimelineSupportingCopy(metric: TimelineMetric, range: StatsTimeRange): String {
    return "${stringResource(metric.descriptionRes)}. ${getRhythmDescription(range)}"
}
