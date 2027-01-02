// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.player

import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.painterResource

import com.kayoi.pixelplayerdesktop.data.model.Lyrics
import com.kayoi.pixelplayerdesktop.data.model.SyncedLine
import com.kayoi.pixelplayerdesktop.data.model.SyncedWord
import com.kayoi.pixelplayerdesktop.generated.resources.Res
import com.kayoi.pixelplayerdesktop.generated.resources.ic_lyrics
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_search
import com.kayoi.pixelplayerdesktop.presentation.components.ContainedLoadingIndicator
import com.kayoi.pixelplayerdesktop.presentation.components.chrome.LocalWindowActive
import com.kayoi.pixelplayerdesktop.presentation.components.BubblesLine
import com.kayoi.pixelplayerdesktop.utils.lyrics.MultiLangRomanizer
import com.kayoi.pixelplayerdesktop.utils.lyrics.lyricOverflowPx

private const val INACTIVE_LINE_SCALE = 17f / 23f

private fun lyricTierSizes(textSize: String): Pair<Float, Float> = when (textSize.lowercase()) {
    "small" -> 18f to 13f
    "large" -> 33f to 24f
    else -> 25f to 18f
}

private fun compactLyricSize(base: TextUnit, isCompact: Boolean, isVeryCompact: Boolean): TextUnit = when {
    isVeryCompact -> (base.value - 4f).sp
    isCompact -> (base.value - 2f).sp
    else -> base
}

private fun compactRomanizationSize(base: TextUnit, isCompact: Boolean): TextUnit =
    if (isCompact) (base.value - 3f).sp else base

// Only items crossing the viewport's fade bands get an offscreen mask, sized to that item
// instead of the whole lyric viewport. Interior items (including the active karaoke line) skip it.
private fun Modifier.lyricEdgeFade(
    listState: LazyListState,
    index: Int,
    fadeHeight: Dp
): Modifier = graphicsLayer {
    val fadePx = edgeFadeHeightPx(listState, fadeHeight.toPx())
    compositingStrategy = if (listState.edgeMaskFlags(index, fadePx) != 0) {
        CompositingStrategy.Offscreen
    } else {
        CompositingStrategy.Auto
    }
}.drawWithContent {
    drawContent()
    val fadePx = edgeFadeHeightPx(listState, fadeHeight.toPx())
    if (fadePx <= 0f) return@drawWithContent
    val layout = listState.layoutInfo
    val item = layout.visibleItemsInfo.firstOrNull { it.index == index } ?: return@drawWithContent
    val itemTop = item.offset.toFloat()
    val itemBottom = itemTop + item.size.toFloat()
    val viewportTop = layout.viewportStartOffset.toFloat()
    val viewportBottom = layout.viewportEndOffset.toFloat()
    if (itemTop < viewportTop + fadePx && itemBottom > viewportTop) {
        val startY = viewportTop - itemTop
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color.Black),
                startY = startY,
                endY = startY + fadePx
            ),
            blendMode = BlendMode.DstIn
        )
    }
    if (itemBottom > viewportBottom - fadePx && itemTop < viewportBottom) {
        val endY = viewportBottom - itemTop
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Black, Color.Transparent),
                startY = endY - fadePx,
                endY = endY
            ),
            blendMode = BlendMode.DstIn
        )
    }
}

private fun edgeFadeHeightPx(listState: LazyListState, fadeHeightPx: Float): Float {
    if (fadeHeightPx <= 0f) return 0f
    val layout = listState.layoutInfo
    val viewportHeight = layout.viewportEndOffset - layout.viewportStartOffset
    return minOf(fadeHeightPx, viewportHeight * 0.5f).coerceAtLeast(0f)
}

private fun LazyListState.edgeMaskFlags(index: Int, fadeHeightPx: Float): Int {
    if (fadeHeightPx <= 0f) return 0
    val layout = layoutInfo
    val item = layout.visibleItemsInfo.firstOrNull { it.index == index } ?: return 0
    val itemTop = item.offset.toFloat()
    val itemBottom = itemTop + item.size.toFloat()
    val viewportTop = layout.viewportStartOffset.toFloat()
    val viewportBottom = layout.viewportEndOffset.toFloat()
    var flags = 0
    if (itemTop < viewportTop + fadeHeightPx && itemBottom > viewportTop) flags = flags or 1
    if (itemBottom > viewportBottom - fadeHeightPx && itemTop < viewportBottom) flags = flags or 2
    return flags
}

@Composable
private fun rememberLyricsVisibility(visibleHeightPx: (() -> Int)?): State<Boolean> {
    val visibleState = remember { mutableStateOf(true) }
    val currentVisibleHeightPx by rememberUpdatedState(visibleHeightPx)
    LaunchedEffect(Unit) {
        snapshotFlow {
            val provider = currentVisibleHeightPx
            provider == null || provider() > 0
        }.collect { visibleState.value = it }
    }
    return visibleState
}

@Composable
fun LyricsView(
    lyrics: Lyrics?,
    isLoading: Boolean = false,
    currentPositionFlow: StateFlow<Long>? = null,
    onSeekToMs: (Long) -> Unit,
    onSearchLyrics: (() -> Unit)? = null,
    isPlaying: Boolean = true,
    playbackSpeed: Float = 1f,
    currentPositionMs: Long = 0L,
    alignment: String = "left",
    textSize: String = "medium",
    syncOffsetMs: Int = 0,
    showRomanization: Boolean = true,
    /** Multiplies the type scale. The mini player shows lyrics in a small panel and needs
     *  its own reading size without changing the full player's preference. */
    textScale: Float = 1f,
    /** How many lines to keep above the active one when auto-scrolling. Null keeps the
     *  default, which varies with the available height. */
    linesAboveActive: Int? = null,
    /** Visible height in px when the list is taller than what the user can actually see,
     *  e.g. a panel that is clipped while being revealed. When set, the active line is
     *  scrolled to a fixed fraction of this rather than of the list's own height. */
    visibleHeightPx: (() -> Int)? = null,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    val lyricTextAlign = when (alignment.lowercase()) {
        "center" -> TextAlign.Center
        "right" -> TextAlign.End
        else -> TextAlign.Start
    }
    val horizontalAlignment = when (alignment.lowercase()) {
        "center" -> Alignment.CenterHorizontally
        "right" -> Alignment.End
        else -> Alignment.Start
    }
    val lyricTransformOrigin = when (alignment.lowercase()) {
        "center" -> TransformOrigin(0.5f, 0.5f)
        "right" -> TransformOrigin(1f, 0.5f)
        else -> TransformOrigin(0f, 0.5f)
    }

    if (isLoading) {
        Box(
            modifier = modifier.fillMaxSize().padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                ContainedLoadingIndicator(
                    containerColor = colors.surfaceContainerHighest.copy(alpha = 0.6f),
                    indicatorColor = colors.primary
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(Res.string.lyrics_loading),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }
        }
        return
    }

    if (lyrics == null || (lyrics.synced.isNullOrEmpty() && lyrics.plain.isNullOrEmpty())) {
        Box(
            modifier = modifier.fillMaxSize().padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    painter = painterResource(Res.drawable.ic_lyrics),
                    contentDescription = null,
                    tint = colors.onSurfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(Res.string.lyrics_not_found),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant.copy(alpha = 0.6f)
                )

                if (onSearchLyrics != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    FilledTonalButton(
                        onClick = onSearchLyrics,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_rounded_search),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(Res.string.lyrics_search_cd))
                    }
                }
            }
        }
        return
    }

    if (!lyrics.synced.isNullOrEmpty()) {
        val syncedLines = lyrics.synced
        val isWindowActive = LocalWindowActive.current
        val positionFlow = currentPositionFlow
        val sampledPositionState = if (positionFlow != null) {
            positionFlow.collectAsState()
        } else {
            rememberUpdatedState(currentPositionMs)
        }
        val rawPositionState = remember(sampledPositionState, syncOffsetMs) {
            derivedStateOf { sampledPositionState.value + syncOffsetMs }
        }
        val initialPositionMs = remember(positionFlow, syncOffsetMs) {
            (positionFlow?.value ?: currentPositionMs) + syncOffsetMs
        }
        val lyricsVisibleState = rememberLyricsVisibility(visibleHeightPx)
        val activeIndexState = remember(syncedLines, rawPositionState) {
            derivedStateOf {
                val currentPos = rawPositionState.value
                syncedLines.indexOfLast { it.time <= currentPos }
            }
        }
        val activeLineHasWordTimingsState = remember(syncedLines, activeIndexState) {
            derivedStateOf {
                syncedLines.getOrNull(activeIndexState.value)?.words?.isNotEmpty() == true
            }
        }
        val interpolatedPositionState = rememberInterpolatedPlaybackPosition(
            sampledPositionState = rawPositionState,
            initialPositionMs = initialPositionMs,
            isPlaying = isPlaying,
            activeLineHasWordTimings = activeLineHasWordTimingsState,
            lyricsVisible = lyricsVisibleState,
            windowActive = isWindowActive,
            playbackSpeed = playbackSpeed
        )

        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val totalHeight = maxHeight
            val isCompact = totalHeight < 280.dp
            val isVeryCompact = totalHeight < 190.dp

            val topPadding = when {
                isVeryCompact -> 8.dp
                isCompact -> 14.dp
                else -> 28.dp
            }
            val bottomPadding = when {
                isVeryCompact -> 16.dp
                isCompact -> 28.dp
                else -> 64.dp
            }
            val itemSpacing = (if (isCompact) 4.dp else 8.dp) * textScale
            val edgeFade = when {
                isVeryCompact -> 8.dp
                isCompact -> 12.dp
                else -> 24.dp
            }

            val (rawMainSize, rawRomanSize) = lyricTierSizes(textSize)
            val baseMainSize = (rawMainSize * textScale).sp
            val baseRomanSize = (rawRomanSize * textScale).sp
            val mainFontSize = compactLyricSize(baseMainSize, isCompact, isVeryCompact)
            val romanizationFontSize = compactRomanizationSize(baseRomanSize, isCompact)

            if (visibleHeightPx != null) {
                // Offset from the active line's own top, so variable item heights (wrapped
                // lines, romanization, background vocals) do not shift the target.
                LaunchedEffect(syncedLines, activeIndexState) {
                    var lastIndex: Int? = null
                    snapshotFlow { activeIndexState.value to visibleHeightPx() }
                        .collectLatest { (index, _) ->
                            if (index !in syncedLines.indices) return@collectLatest
                            val panel = visibleHeightPx()
                            if (panel <= 0) return@collectLatest
                            val anchor = (panel * 0.33f).toInt()
                            // The anchor places the top of the line, which assumes roughly one
                            // row. A wrapped CJK line plus its romanization is taller than the
                            // room that leaves below it, so the top has to give way — but it
                            // has to give way *before* the move, not after: correcting once the
                            // scroll lands reads as the list sliding and then snapping.
                            val measured = listState.layoutInfo.visibleItemsInfo
                                .firstOrNull { it.index == index }
                            val topPx = if (measured != null) {
                                anchor.coerceAtMost(
                                    (panel - panel / 8 - measured.size).coerceAtLeast(0)
                                )
                            } else {
                                anchor
                            }

                            val indexChanged = lastIndex != null && lastIndex != index
                            lastIndex = index
                            if (indexChanged) {
                                listState.animateScrollToItem(index, scrollOffset = -topPx)
                            } else {
                                listState.scrollToItem(index, scrollOffset = -topPx)
                            }

                            // A line that was off screen could not be measured up front, so
                            // whatever it still overflows by is settled smoothly rather than
                            // snapped.
                            val info = listState.layoutInfo.visibleItemsInfo
                                .firstOrNull { it.index == index } ?: return@collectLatest
                            val overflow = lyricOverflowPx(
                                panelHeightPx = listState.layoutInfo.viewportSize.height,
                                itemTopPx = info.offset,
                                itemHeightPx = info.size
                            )
                            if (overflow > 0) {
                                listState.animateScrollBy(overflow.toFloat(), tween(160))
                            }
                        }
                }
            } else {
                LaunchedEffect(activeIndexState, isCompact, isVeryCompact, linesAboveActive) {
                    snapshotFlow { activeIndexState.value }.collectLatest { activeIndex ->
                        if (activeIndex in syncedLines.indices) {
                            val targetIndex = when {
                                linesAboveActive != null -> (activeIndex - linesAboveActive).coerceAtLeast(0)
                                isVeryCompact -> activeIndex
                                isCompact -> (activeIndex - 1).coerceAtLeast(0)
                                else -> (activeIndex - 2).coerceAtLeast(0)
                            }
                            listState.animateScrollToItem(targetIndex)
                        } else if (activeIndex < 0) {
                            listState.animateScrollToItem(0)
                        }
                    }
                }
            }

            val hasKana = remember(syncedLines) {
                syncedLines.any { line -> line.line.any { it in '\u3040'..'\u309F' || it in '\u30A0'..'\u30FF' } }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (isCompact) 12.dp else 16.dp),
                contentPadding = PaddingValues(top = topPadding, bottom = bottomPadding),
                verticalArrangement = Arrangement.spacedBy(itemSpacing)
            ) {
            itemsIndexed(syncedLines) { index, line ->
                val activeIndex = activeIndexState.value
                val isActive = activeIndex >= 0 && index == activeIndex
                val isPast = activeIndex >= 0 && index < activeIndex

                if (line.line.isBlank()) {
                    BubblesLine(
                        isActive = isActive,
                        isPlaying = isPlaying,
                        color = colors.primary,
                        alignment = alignment,
                        onSeek = { onSeekToMs(((line.time - syncOffsetMs).toLong()).coerceAtLeast(0L)) },
                        modifier = Modifier.lyricEdgeFade(listState, index, edgeFade)
                    )
                } else {
                    val scaleAnim = animateFloatAsState(
                        targetValue = if (isActive) 1f else INACTIVE_LINE_SCALE,
                        animationSpec = spring(stiffness = Spring.StiffnessLow),
                        label = "lyricScale"
                    )

                    val alphaAnim = animateFloatAsState(
                        targetValue = when {
                            isActive -> 1f
                            isPast -> 0.85f
                            else -> 0.38f
                        },
                        animationSpec = spring(stiffness = Spring.StiffnessLow),
                        label = "lyricAlpha"
                    )

                    val textColor = if (isActive) {
                        colors.primary
                    } else if (isPast) {
                        colors.onSurface
                    } else {
                        colors.onSurfaceVariant
                    }

                    val romanization = remember(line, hasKana) {
                        line.romanization?.takeIf { it.isNotBlank() }
                            ?: if (MultiLangRomanizer.isScriptThatNeedsRomanization(line.line)) {
                                MultiLangRomanizer.romanizeText(line.line, hasKana)
                            } else null
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .lyricEdgeFade(listState, index, edgeFade)
                            .padding(horizontal = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSeekToMs(((line.time - syncOffsetMs).toLong()).coerceAtLeast(0L)) }
                            .padding(horizontal = 8.dp, vertical = 3.dp * textScale)
                            .graphicsLayer {
                                scaleX = scaleAnim.value
                                scaleY = scaleAnim.value
                                alpha = alphaAnim.value
                                transformOrigin = lyricTransformOrigin
                            },
                        horizontalAlignment = horizontalAlignment
                    ) {
                        if (line.words.isNullOrEmpty() || !isActive) {
                            if (line.line.isNotBlank()) {
                                Text(
                                    text = line.line,
                                    fontSize = mainFontSize,
                                    lineHeight = mainFontSize * 1.3f,
                                    fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = textColor,
                                    textAlign = lyricTextAlign,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        } else {
                            WordSyncedLineContent(
                                line = line,
                                isActive = isActive,
                                isPast = isPast,
                                positionState = interpolatedPositionState,
                                nextLineStartMs = syncedLines.getOrNull(index + 1)?.time ?: 0,
                                alignment = alignment,
                                activeColor = colors.primary,
                                inactiveColor = colors.onSurfaceVariant.copy(alpha = 0.55f),
                                pastColor = colors.onSurface,
                                fontSize = mainFontSize
                            )
                        }

                        if (showRomanization && !romanization.isNullOrBlank()) {
                            Text(
                                text = romanization,
                                fontSize = romanizationFontSize,
                                fontWeight = FontWeight.Normal,
                                color = textColor.copy(alpha = if (isActive) 0.85f else 0.75f),
                                textAlign = lyricTextAlign,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = if (isCompact) 2.dp else 3.dp)
                            )
                        }

                        if (!line.background?.text.isNullOrBlank()) {
                            Text(
                                text = line.background.text,
                                fontSize = if (line.line.isBlank()) mainFontSize else romanizationFontSize,
                                fontWeight = if (line.line.isBlank() && isActive) FontWeight.ExtraBold else FontWeight.Normal,
                                fontStyle = FontStyle.Italic,
                                color = textColor.copy(alpha = if (isActive) 0.85f else 0.65f),
                                textAlign = lyricTextAlign,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = if (line.line.isBlank()) 0.dp else if (isCompact) 2.dp else 3.dp)
                            )
                        }

                        // Translations sit under the line they translate, in the same smaller
                        // secondary style the mobile app uses (0.75x, normal weight).
                        if (!line.translation.isNullOrBlank()) {
                            Text(
                                text = line.translation,
                                fontSize = romanizationFontSize,
                                fontWeight = FontWeight.Normal,
                                color = textColor.copy(alpha = if (isActive) 0.85f else 0.75f),
                                textAlign = lyricTextAlign,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = if (isCompact) 2.dp else 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
} else if (!lyrics.plain.isNullOrEmpty()) {
        val hasKana = remember(lyrics.plain) {
            lyrics.plain.any { line -> line.any { it in '\u3040'..'\u309F' || it in '\u30A0'..'\u30FF' } }
        }
        val plainListState = rememberLazyListState()

        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val totalHeight = maxHeight
            val isCompact = totalHeight < 280.dp
            val isVeryCompact = totalHeight < 190.dp
            val topPadding = if (isCompact) 12.dp else 28.dp
            val bottomPadding = if (isCompact) 20.dp else 56.dp
            val itemSpacing = (if (isCompact) 4.dp else 8.dp) * textScale
            val edgeFade = when {
                isVeryCompact -> 8.dp
                isCompact -> 12.dp
                else -> 24.dp
            }

            val (rawMainSize, rawRomanSize) = lyricTierSizes(textSize)
            val plainMainFontSize = compactLyricSize(
                (rawMainSize * INACTIVE_LINE_SCALE * textScale).sp,
                isCompact = isCompact,
                isVeryCompact = isVeryCompact
            )
            val plainRomanFontSize = compactRomanizationSize(
                (rawRomanSize * 0.8f * textScale).sp,
                isCompact = isCompact
            )

            LazyColumn(
                state = plainListState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (isCompact) 12.dp else 16.dp),
                contentPadding = PaddingValues(top = topPadding, bottom = bottomPadding),
                verticalArrangement = Arrangement.spacedBy(itemSpacing)
            ) {
            itemsIndexed(lyrics.plain) { index, rawLine ->
                val parts = remember(rawLine) { rawLine.split("\n") }
                val primary = parts.firstOrNull().orEmpty()
                val romanization = remember(rawLine, primary, hasKana) {
                    if (parts.size > 1 && MultiLangRomanizer.isScriptThatNeedsRomanization(primary)) {
                        parts[1]
                    } else if (MultiLangRomanizer.isScriptThatNeedsRomanization(primary)) {
                        MultiLangRomanizer.romanizeText(primary, hasKana)
                    } else null
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .lyricEdgeFade(plainListState, index, edgeFade)
                        .padding(vertical = 3.dp * textScale, horizontal = 12.dp),
                    horizontalAlignment = horizontalAlignment
                ) {
                    Text(
                        text = primary,
                        fontSize = plainMainFontSize,
                        color = colors.onSurface.copy(alpha = 0.85f),
                        textAlign = lyricTextAlign,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (showRomanization && !romanization.isNullOrBlank()) {
                        Text(
                            text = romanization,
                            fontSize = plainRomanFontSize,
                            color = colors.onSurfaceVariant.copy(alpha = 0.7f),
                            textAlign = lyricTextAlign,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp)
                        )
                    }
                }
            }
        }
    }
}
}

@Composable
private fun WordSyncedLineContent(
    line: SyncedLine,
    isActive: Boolean,
    isPast: Boolean,
    positionState: State<Long>,
    nextLineStartMs: Int,
    alignment: String,
    activeColor: Color,
    inactiveColor: Color,
    pastColor: Color,
    fontSize: TextUnit = 23.sp,
    modifier: Modifier = Modifier
) {
    val words = line.words ?: return
    val clusters = remember(words) { clusterSyncedWords(words) }
    val lineEndTime = remember(line, nextLineStartMs) {
        resolveLineEndTimeMs(line, nextLineStartMs)
    }
    val wordSyncState = remember(words, line.time, lineEndTime, positionState) {
        WordSyncState(
            words = words,
            lineStartTimeMs = line.time.toLong(),
            lineEndTimeMs = lineEndTime,
            positionState = positionState
        )
    }

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = when (alignment.lowercase()) {
            "center" -> Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
            "right" -> Arrangement.spacedBy(4.dp, Alignment.End)
            else -> Arrangement.spacedBy(4.dp, Alignment.Start)
        },
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        clusters.forEach { cluster ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                cluster.words.forEachIndexed { clusterOffset, word ->
                    val wordIndex = cluster.startIndex + clusterOffset
                    key("${line.time}_${word.time}_${word.word}_$wordIndex") {
                        LyricWordSpan(
                            word = word,
                            wordIndex = wordIndex,
                            wordSyncState = wordSyncState,
                            isActive = isActive,
                            isPast = isPast,
                            activeColor = activeColor,
                            inactiveColor = inactiveColor,
                            pastColor = pastColor,
                            fontSize = fontSize
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LyricWordSpan(
    word: SyncedWord,
    wordIndex: Int,
    wordSyncState: WordSyncState,
    isActive: Boolean,
    isPast: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    pastColor: Color,
    fontSize: TextUnit = 23.sp,
    modifier: Modifier = Modifier
) {
    val isHighlighted by remember(wordSyncState, wordIndex, isActive, isPast) {
        derivedStateOf {
            if (isActive) wordSyncState.isHighlighted(wordIndex) else isPast
        }
    }

    val textColor = when {
        isHighlighted && isActive -> activeColor
        isPast -> pastColor
        else -> inactiveColor
    }

    Text(
        text = word.word,
        fontSize = fontSize,
        fontWeight = FontWeight.ExtraBold,
        color = textColor,
        modifier = modifier.graphicsLayer {
            val scale = if (isActive) wordSyncState.scaleFor(wordIndex) else 1f
            scaleX = scale
            scaleY = scale
            transformOrigin = TransformOrigin(0.5f, 0.5f)
        }
    )
}
