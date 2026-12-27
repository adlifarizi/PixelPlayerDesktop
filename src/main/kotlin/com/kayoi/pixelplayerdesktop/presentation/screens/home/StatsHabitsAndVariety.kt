// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.home


import java.text.NumberFormat
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

import androidx.compose.animation.AnimatedVisibility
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
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

import com.kayoi.pixelplayerdesktop.data.model.PlaybackStatsSummary
import com.kayoi.pixelplayerdesktop.data.model.Song
import com.kayoi.pixelplayerdesktop.data.model.StatsTimeRange
import com.kayoi.pixelplayerdesktop.data.model.TimelineEntry
import com.kayoi.pixelplayerdesktop.generated.resources.Res
import com.kayoi.pixelplayerdesktop.generated.resources.ic_outlined_auto_graph
import com.kayoi.pixelplayerdesktop.generated.resources.ic_outlined_bolt
import com.kayoi.pixelplayerdesktop.generated.resources.ic_outlined_calendar_month
import com.kayoi.pixelplayerdesktop.generated.resources.ic_outlined_hearing
import com.kayoi.pixelplayerdesktop.generated.resources.ic_outlined_play_circle_outline
import com.kayoi.pixelplayerdesktop.generated.resources.stats_active_day_count
import com.kayoi.pixelplayerdesktop.generated.resources.stats_day_count
import com.kayoi.pixelplayerdesktop.generated.resources.stats_habit_avg_session
import com.kayoi.pixelplayerdesktop.generated.resources.stats_habit_longest_session
import com.kayoi.pixelplayerdesktop.generated.resources.stats_habit_longest_streak
import com.kayoi.pixelplayerdesktop.generated.resources.stats_habit_most_active_day
import com.kayoi.pixelplayerdesktop.generated.resources.stats_habit_sessions_per_day
import com.kayoi.pixelplayerdesktop.generated.resources.stats_listening_habits
import com.kayoi.pixelplayerdesktop.generated.resources.stats_listening_variety_subtitle
import com.kayoi.pixelplayerdesktop.generated.resources.stats_listening_variety_title
import com.kayoi.pixelplayerdesktop.generated.resources.stats_no_activity_subtitle
import com.kayoi.pixelplayerdesktop.generated.resources.stats_no_activity_title
import com.kayoi.pixelplayerdesktop.generated.resources.stats_no_concentration_subtitle
import com.kayoi.pixelplayerdesktop.generated.resources.stats_no_concentration_title
import com.kayoi.pixelplayerdesktop.generated.resources.stats_no_playback_yet
import com.kayoi.pixelplayerdesktop.generated.resources.stats_session_count
import com.kayoi.pixelplayerdesktop.generated.resources.stats_variety_avg_plays_per_track
import com.kayoi.pixelplayerdesktop.generated.resources.stats_variety_others
import com.kayoi.pixelplayerdesktop.generated.resources.stats_variety_top1
import com.kayoi.pixelplayerdesktop.generated.resources.stats_variety_top23
import com.kayoi.pixelplayerdesktop.generated.resources.stats_variety_top3_share
import com.kayoi.pixelplayerdesktop.presentation.components.AsyncArtworkImage
import com.kayoi.pixelplayerdesktop.presentation.viewmodel.PlayerViewModel
import com.kayoi.pixelplayerdesktop.ui.theme.RoundedStarShape
import com.kayoi.pixelplayerdesktop.ui.theme.ShapeCache
import com.kayoi.pixelplayerdesktop.utils.formatListeningDurationCompact


@Composable
internal fun ListeningHabitsGrid(
    summary: PlaybackStatsSummary,
    modifier: Modifier = Modifier
) {
    val timelineShowsPeakDay = summary.range == StatsTimeRange.DAY || summary.range == StatsTimeRange.WEEK

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(Res.string.stats_listening_habits),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val sessionsText = pluralStringResource(Res.plurals.stats_session_count, summary.totalSessions, summary.totalSessions)
                HabitTile(
                    icon = Res.drawable.ic_outlined_hearing,
                    iconShape = CircleShape,
                    iconContainer = MaterialTheme.colorScheme.primaryContainer,
                    onIconContainer = MaterialTheme.colorScheme.onPrimaryContainer,
                    value = formatListeningDurationCompact(summary.averageSessionDurationMs),
                    label = stringResource(Res.string.stats_habit_avg_session),
                    supporting = sessionsText,
                    shape = bentoShape(0),
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                if (timelineShowsPeakDay) {
                    val daysText = pluralStringResource(Res.plurals.stats_day_count, summary.longestStreakDays, summary.longestStreakDays)
                    HabitTile(
                        icon = Res.drawable.ic_outlined_calendar_month,
                        iconShape = ShapeCache.ExpressiveAvatar,
                        iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                        onIconContainer = MaterialTheme.colorScheme.onSecondaryContainer,
                        value = daysText,
                        label = stringResource(Res.string.stats_habit_longest_streak),
                        supporting = null,
                        shape = bentoShape(1),
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                } else {
                    val activeDayValue = summary.peakDayLabel?.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() } ?: "—"
                    val activeDaySupporting = if (summary.peakDayDurationMs > 0L) {
                        formatListeningDurationCompact(summary.peakDayDurationMs)
                    } else {
                        stringResource(Res.string.stats_no_playback_yet)
                    }
                    HabitTile(
                        icon = Res.drawable.ic_outlined_calendar_month,
                        iconShape = ShapeCache.ExpressiveAvatar,
                        iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                        onIconContainer = MaterialTheme.colorScheme.onSecondaryContainer,
                        value = activeDayValue,
                        label = stringResource(Res.string.stats_habit_most_active_day),
                        supporting = activeDaySupporting,
                        shape = bentoShape(1),
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val longestSessionValue = if (summary.longestSessionDurationMs > 0L) {
                    formatListeningDurationCompact(summary.longestSessionDurationMs)
                } else {
                    "—"
                }
                HabitTile(
                    icon = Res.drawable.ic_outlined_bolt,
                    iconShape = RoundedStarShape(sides = 8, curve = 0.1, rotation = 0f),
                    iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
                    onIconContainer = MaterialTheme.colorScheme.onTertiaryContainer,
                    value = longestSessionValue,
                    label = stringResource(Res.string.stats_habit_longest_session),
                    supporting = null,
                    shape = bentoShape(2),
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                val activeDaysText = pluralStringResource(Res.plurals.stats_active_day_count, summary.activeDays, summary.activeDays)
                val avgSessionsPerDay = summary.averageSessionsPerDay
                HabitTile(
                    icon = Res.drawable.ic_outlined_auto_graph,
                    iconShape = RoundedCornerShape(12.dp),
                    iconContainer = MaterialTheme.colorScheme.primaryContainer,
                    onIconContainer = MaterialTheme.colorScheme.onPrimaryContainer,
                    value = String.format(Locale.getDefault(), "%.1f", avgSessionsPerDay),
                    label = stringResource(Res.string.stats_habit_sessions_per_day),
                    supporting = activeDaysText,
                    shape = bentoShape(3),
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
        }
    }
}

@Composable
private fun HabitTile(
    icon: DrawableResource,
    iconShape: Shape,
    iconContainer: Color,
    onIconContainer: Color,
    value: String,
    label: String,
    supporting: String?,
    shape: Shape,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(shape)
            .background(colors.surfaceContainer)
            .padding(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(iconShape)
                .background(iconContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = onIconContainer,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(
            Modifier
                .weight(1f)
                .heightIn(min = 18.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (supporting != null) {
            Text(
                text = supporting,
                modifier = Modifier.padding(top = 2.dp),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class VarietySlice(
    val label: String,
    val durationMs: Long,
    val share: Float
)

@Composable
private fun varietySlices(summary: PlaybackStatsSummary): List<VarietySlice> {
    val durations = summary.songs.map { it.totalDurationMs }.sortedDescending()
    val total = durations.sum().coerceAtLeast(1L)
    val topOne = durations.firstOrNull() ?: 0L
    val topTwoThree = durations.drop(1).take(2).sum()
    val others = (total - topOne - topTwoThree).coerceAtLeast(0L)
    return listOf(
        VarietySlice(stringResource(Res.string.stats_variety_top1), topOne, topOne.toFloat() / total),
        VarietySlice(stringResource(Res.string.stats_variety_top23), topTwoThree, topTwoThree.toFloat() / total),
        VarietySlice(stringResource(Res.string.stats_variety_others), others, others.toFloat() / total)
    ).filter { it.durationMs > 0L }
}

@Composable
internal fun ListeningVarietyCard(
    summary: PlaybackStatsSummary,
    modifier: Modifier = Modifier
) {
    val slices = varietySlices(summary)
    val sliceColors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.secondary
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(Res.string.stats_listening_variety_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(Res.string.stats_listening_variety_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (slices.isEmpty()) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp, horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_outlined_auto_graph),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = stringResource(Res.string.stats_no_concentration_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(Res.string.stats_no_concentration_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            return@Column
        }

        val topThreeShare = slices
            .filter { it.label != stringResource(Res.string.stats_variety_others) }
            .sumOf { it.share.toDouble() }
            .toFloat()
        val playCount = if (summary.totalPlayCount > 0) summary.totalPlayCount else summary.songs.sumOf { it.playCount }
        val averagePlaysPerTrack = playCount.toFloat() / summary.songs.size.coerceAtLeast(1)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            VarietyCapsuleBar(slices = slices, colors = sliceColors)

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                slices.forEachIndexed { index, slice ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(sliceColors[index])
                        )
                        Text(
                            text = slice.label,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = formatListeningDurationCompact(slice.durationMs),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VarietyMetricPill(
                    value = "${(topThreeShare * 100f).roundToInt()}%",
                    label = stringResource(Res.string.stats_variety_top3_share),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                VarietyMetricPill(
                    value = String.format(Locale.getDefault(), "%.1f", averagePlaysPerTrack),
                    label = stringResource(Res.string.stats_variety_avg_plays_per_track),
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }
    }
}

@Composable
private fun VarietyCapsuleBar(
    slices: List<VarietySlice>,
    colors: List<Color>,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(22.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        slices.forEachIndexed { index, slice ->
            val first = index == 0
            val last = index == slices.lastIndex
            val outer = 11.dp
            val inner = 4.dp
            val weight = slice.share.coerceAtLeast(0.03f)
            Box(
                modifier = Modifier
                    .weight(weight)
                    .fillMaxHeight()
                    .clip(
                        RoundedCornerShape(
                            topStart = if (first) outer else inner,
                            bottomStart = if (first) outer else inner,
                            topEnd = if (last) outer else inner,
                            bottomEnd = if (last) outer else inner
                        )
                    )
                    .background(colors[index])
            )
        }
    }
}

@Composable
private fun VarietyMetricPill(
    value: String,
    label: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(containerColor)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor.copy(alpha = 0.8f),
            maxLines = 2
        )
    }
}

@Composable
internal fun StatsEmptyState(
    range: StatsTimeRange,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerHigh),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 44.dp, horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(colors.primaryContainer.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_outlined_play_circle_outline),
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Text(
                    text = stringResource(Res.string.stats_no_activity_title, stringResource(range.displayNameRes)),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface
                )

                Text(
                    text = stringResource(Res.string.stats_no_activity_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

