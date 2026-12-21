// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.settings.appearance

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kayoi.pixelplayerdesktop.data.preferences.PlayerLayoutMode
import com.kayoi.pixelplayerdesktop.generated.resources.*
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_check
import com.kayoi.pixelplayerdesktop.presentation.screens.settings.SettingsHeader
import com.kayoi.pixelplayerdesktop.presentation.screens.settings.SettingsSubsection
import com.kayoi.pixelplayerdesktop.presentation.screens.settings.getGroupShape
import com.kayoi.pixelplayerdesktop.presentation.viewmodel.PlayerViewModel
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun PlayerStyleDetailScreen(
    viewModel: PlayerViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    val currentLayoutMode by viewModel.playerLayoutMode.collectAsState()

    val classicTitle = stringResource(Res.string.player_layout_classic_title)
    val classicDesc = stringResource(Res.string.player_layout_classic_desc)
    val immersiveTitle = stringResource(Res.string.player_layout_immersive_title)
    val immersiveDesc = stringResource(Res.string.player_layout_immersive_desc)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isCompact = maxWidth < 600.dp
        val isStacked = maxWidth < 520.dp
        val horizontalPadding = if (maxWidth < 540.dp) 16.dp else 28.dp

        Column(modifier = Modifier.fillMaxSize()) {
            SettingsHeader(
                title = stringResource(Res.string.settings_player_layout_title),
                subtitle = stringResource(Res.string.player_layout_subtitle),
                horizontalPadding = horizontalPadding
            )

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(
                    start = horizontalPadding,
                    end = horizontalPadding,
                    top = 8.dp,
                    bottom = 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    SettingsSubsection(title = stringResource(Res.string.player_layout_section_preview)) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = colors.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isStacked) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 18.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    LayoutPreviewTile(
                                        mode = PlayerLayoutMode.CLASSIC,
                                        label = classicTitle,
                                        selected = currentLayoutMode == PlayerLayoutMode.CLASSIC,
                                        onClick = { viewModel.setPlayerLayoutMode(PlayerLayoutMode.CLASSIC) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    LayoutPreviewTile(
                                        mode = PlayerLayoutMode.IMMERSIVE,
                                        label = immersiveTitle,
                                        selected = currentLayoutMode == PlayerLayoutMode.IMMERSIVE,
                                        onClick = { viewModel.setPlayerLayoutMode(PlayerLayoutMode.IMMERSIVE) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = if (isCompact) 14.dp else 24.dp, vertical = 22.dp),
                                    horizontalArrangement = Arrangement.spacedBy(if (isCompact) 12.dp else 20.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LayoutPreviewTile(
                                        mode = PlayerLayoutMode.CLASSIC,
                                        label = classicTitle,
                                        selected = currentLayoutMode == PlayerLayoutMode.CLASSIC,
                                        onClick = { viewModel.setPlayerLayoutMode(PlayerLayoutMode.CLASSIC) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    LayoutPreviewTile(
                                        mode = PlayerLayoutMode.IMMERSIVE,
                                        label = immersiveTitle,
                                        selected = currentLayoutMode == PlayerLayoutMode.IMMERSIVE,
                                        onClick = { viewModel.setPlayerLayoutMode(PlayerLayoutMode.IMMERSIVE) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    SettingsSubsection(title = stringResource(Res.string.player_layout_section_layouts)) {
                        PlayerLayoutOptionRow(
                            mode = PlayerLayoutMode.CLASSIC,
                            title = classicTitle,
                            description = classicDesc,
                            selected = currentLayoutMode == PlayerLayoutMode.CLASSIC,
                            shape = getGroupShape(0, 2),
                            onClick = { viewModel.setPlayerLayoutMode(PlayerLayoutMode.CLASSIC) }
                        )
                        PlayerLayoutOptionRow(
                            mode = PlayerLayoutMode.IMMERSIVE,
                            title = immersiveTitle,
                            description = immersiveDesc,
                            selected = currentLayoutMode == PlayerLayoutMode.IMMERSIVE,
                            shape = getGroupShape(1, 2),
                            onClick = { viewModel.setPlayerLayoutMode(PlayerLayoutMode.IMMERSIVE) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LayoutPreviewTile(
    mode: PlayerLayoutMode,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val scale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.94f,
        animationSpec = tween(220),
        label = "previewScale"
    )
    val labelBgColor by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer else Color.Transparent,
        animationSpec = tween(220),
        label = "previewLabelBg"
    )
    val labelTextColor by animateColorAsState(
        targetValue = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
        animationSpec = tween(220),
        label = "previewLabelText"
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    alpha = if (selected) 1f else 0.72f
                }
        ) {
            when (mode) {
                PlayerLayoutMode.CLASSIC -> ClassicLayoutPreview(
                    selected = selected,
                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                )
                PlayerLayoutMode.IMMERSIVE -> ImmersiveLayoutPreview(
                    selected = selected,
                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                )
            }
        }

        Surface(
            shape = CircleShape,
            color = labelBgColor
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = labelTextColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }
    }
}

private fun DrawScope.drawPill(
    color: Color,
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    radius: Float = minOf(w, h) / 2f
) {
    if (w <= 0f || h <= 0f) return
    drawRoundRect(
        color = color,
        topLeft = Offset(x, y),
        size = Size(w, h),
        cornerRadius = CornerRadius(radius, radius)
    )
}

private fun DrawScope.drawGroupedSegment(
    color: Color,
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    leftRadius: Float,
    rightRadius: Float
) {
    if (w <= 0f || h <= 0f) return
    val lr = CornerRadius(leftRadius, leftRadius)
    val rr = CornerRadius(rightRadius, rightRadius)
    val path = Path().apply {
        addRoundRect(
            RoundRect(
                rect = Rect(x, y, x + w, y + h),
                topLeft = lr,
                bottomLeft = lr,
                topRight = rr,
                bottomRight = rr
            )
        )
    }
    drawPath(path = path, color = color)
}

@Composable
private fun ClassicLayoutPreview(
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val surfaceBg by animateColorAsState(
        targetValue = if (selected) colors.surface else colors.surfaceContainerLow,
        animationSpec = tween(220),
        label = "classicBg"
    )
    val cardBg by animateColorAsState(
        targetValue = if (selected) colors.surfaceContainerLow else colors.surfaceContainer,
        animationSpec = tween(220),
        label = "classicCard"
    )
    val heroBg by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer else colors.surfaceContainerHighest,
        animationSpec = tween(220),
        label = "classicHero"
    )
    val accent by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.45f),
        animationSpec = tween(220),
        label = "classicAccent"
    )
    val onHeroStrong = if (selected) colors.onPrimaryContainer else colors.onSurface.copy(alpha = 0.72f)
    val onHeroMuted = onHeroStrong.copy(alpha = 0.42f)
    val controlBtnBg = if (selected) colors.onPrimaryContainer.copy(alpha = 0.16f) else colors.onSurface.copy(alpha = 0.12f)
    val headerPillBg = colors.surfaceContainerHighest
    val onSurfaceStrong = colors.onSurface.copy(alpha = if (selected) 0.72f else 0.45f)
    val onSurfaceMuted = colors.onSurfaceVariant.copy(alpha = if (selected) 0.36f else 0.22f)
    val artTop = if (selected) colors.primary.copy(alpha = 0.72f) else colors.onSurfaceVariant.copy(alpha = 0.34f)
    val artBottom = if (selected) colors.tertiary.copy(alpha = 0.65f) else colors.onSurfaceVariant.copy(alpha = 0.2f)
    val activeQueueBg = if (selected) colors.primaryContainer else colors.surfaceContainerHighest
    val activeQueueFg = if (selected) colors.onPrimaryContainer else colors.onSurface.copy(alpha = 0.6f)
    val borderColor = if (selected) colors.outlineVariant.copy(alpha = 0.5f) else Color.Transparent

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(surfaceBg)
    ) {
        val w = size.width
        val h = size.height
        val pad = w * 0.018f
        val gap = w * 0.015f

        val headerH = h * 0.068f
        val headerY = pad
        val headerCy = headerY + headerH / 2f

        val backR = headerH * 0.44f
        drawCircle(
            color = headerPillBg,
            radius = backR,
            center = Offset(pad + backR, headerCy)
        )
        drawPill(
            color = onSurfaceStrong,
            x = pad + backR * 2f + w * 0.012f,
            y = headerCy - headerH * 0.2f,
            w = w * 0.088f,
            h = headerH * 0.4f
        )

        val winGroupW = w * 0.064f
        val winX = w - pad - winGroupW
        val pillH = headerH * 0.8f
        val pillY = headerCy - pillH / 2f
        drawPill(
            color = headerPillBg,
            x = winX,
            y = pillY,
            w = winGroupW,
            h = pillH
        )

        val ctrlCount = 5
        val ctrlPillW = w * 0.022f
        val ctrlGap = w * 0.0022f
        val ctrlGroupW = ctrlCount * ctrlPillW + (ctrlCount - 1) * ctrlGap
        val ctrlStartX = winX - gap * 0.7f - ctrlGroupW
        val outerR = pillH * 0.48f
        val innerR = pillH * 0.12f
        for (i in 0 until ctrlCount) {
            val px = ctrlStartX + i * (ctrlPillW + ctrlGap)
            drawGroupedSegment(
                color = if (i == 1 && selected) accent.copy(alpha = 0.85f) else headerPillBg,
                x = px,
                y = pillY,
                w = ctrlPillW,
                h = pillH,
                leftRadius = if (i == 0) outerR else innerR,
                rightRadius = if (i == ctrlCount - 1) outerR else innerR
            )
        }

        val bodyY = headerY + headerH + gap * 0.8f
        val bodyH = h - bodyY - pad
        val rightW = w * 0.252f
        val leftW = w - pad * 2f - rightW - gap
        val rightX = pad + leftW + gap
        val cardRadius = w * 0.018f

        val heroH = bodyH * 0.375f
        drawRoundRect(
            color = heroBg,
            topLeft = Offset(pad, bodyY),
            size = Size(leftW, heroH),
            cornerRadius = CornerRadius(cardRadius, cardRadius)
        )

        val heroPad = heroH * 0.1f
        val artSide = heroH - heroPad * 2f
        val artX = pad + heroPad
        val artY = bodyY + heroPad
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(artTop, artBottom),
                start = Offset(artX, artY),
                end = Offset(artX + artSide, artY + artSide)
            ),
            topLeft = Offset(artX, artY),
            size = Size(artSide, artSide),
            cornerRadius = CornerRadius(cardRadius * 0.75f, cardRadius * 0.75f)
        )

        val volColW = leftW * 0.044f
        val volX = pad + leftW - heroPad - volColW
        val volTrackW = volColW * 0.42f
        val volTrackX = volX + (volColW - volTrackW) / 2f
        val volTopY = bodyY + heroPad * 1.15f
        val volTrackH = heroH - heroPad * 2.3f
        drawPill(
            color = accent.copy(alpha = 0.88f),
            x = volTrackX,
            y = volTopY,
            w = volTrackW,
            h = volTrackH
        )

        val midX = artX + artSide + heroPad * 0.9f
        val midW = volX - midX - heroPad * 0.75f

        val favSide = heroH * 0.18f
        val favX = midX + midW - favSide
        val favY = bodyY + heroPad * 1.1f
        drawRoundRect(
            color = if (selected) accent.copy(alpha = 0.9f) else controlBtnBg,
            topLeft = Offset(favX, favY),
            size = Size(favSide, favSide),
            cornerRadius = CornerRadius(favSide * 0.28f, favSide * 0.28f)
        )
        drawPill(
            color = onHeroStrong,
            x = midX,
            y = favY + favSide * 0.14f,
            w = (midW - favSide) * 0.62f,
            h = heroH * 0.095f
        )
        drawPill(
            color = onHeroMuted,
            x = midX,
            y = favY + favSide * 0.82f,
            w = (midW - favSide) * 0.24f,
            h = heroH * 0.055f
        )

        val progY = bodyY + heroH * 0.51f
        val progH = heroH * 0.028f
        drawPill(
            color = onHeroMuted.copy(alpha = 0.35f),
            x = midX,
            y = progY,
            w = midW,
            h = progH
        )
        drawPill(
            color = accent,
            x = midX,
            y = progY,
            w = midW * 0.14f,
            h = progH
        )
        val metaY = progY + heroH * 0.055f
        val metaH = heroH * 0.042f
        drawPill(color = onHeroMuted, x = midX, y = metaY, w = midW * 0.065f, h = metaH)
        drawPill(color = onHeroMuted, x = midX + midW * 0.935f, y = metaY, w = midW * 0.065f, h = metaH)
        drawPill(
            color = controlBtnBg,
            x = midX + midW * 0.38f,
            y = metaY - metaH * 0.18f,
            w = midW * 0.24f,
            h = metaH * 1.4f
        )

        val trY = bodyY + heroH * 0.68f
        val trH = heroH * 0.21f
        val trGap = midW * 0.014f
        val sideCircleD = trH * 0.72f
        val remW = midW - sideCircleD * 2f - trGap * 4f
        val prevW = remW * 0.29f
        val playW = remW * 0.42f
        val nextW = remW * 0.29f

        var tx = midX
        drawCircle(
            color = controlBtnBg,
            radius = sideCircleD / 2f,
            center = Offset(tx + sideCircleD / 2f, trY + trH / 2f)
        )
        tx += sideCircleD + trGap
        drawPill(color = controlBtnBg, x = tx, y = trY, w = prevW, h = trH)
        tx += prevW + trGap
        drawPill(
            color = if (selected) accent else onHeroStrong.copy(alpha = 0.6f),
            x = tx,
            y = trY,
            w = playW,
            h = trH
        )
        tx += playW + trGap
        drawPill(color = controlBtnBg, x = tx, y = trY, w = nextW, h = trH)
        tx += nextW + trGap
        drawCircle(
            color = controlBtnBg,
            radius = sideCircleD / 2f,
            center = Offset(tx + sideCircleD / 2f, trY + trH / 2f)
        )

        val lyrY = bodyY + heroH + gap * 0.8f
        val lyrH = bodyH - heroH - gap * 0.8f
        drawRoundRect(
            color = cardBg,
            topLeft = Offset(pad, lyrY),
            size = Size(leftW, lyrH),
            cornerRadius = CornerRadius(cardRadius, cardRadius)
        )
        val lyrPadX = leftW * 0.03f
        val lyrHeaderCy = lyrY + lyrH * 0.09f
        drawPill(
            color = onSurfaceStrong,
            x = pad + lyrPadX,
            y = lyrHeaderCy - lyrH * 0.02f,
            w = leftW * 0.1f,
            h = lyrH * 0.04f
        )

        val lyrWidths = floatArrayOf(0.42f, 0.48f, 0.38f, 0.45f, 0.36f, 0.42f)
        val lyrStartY = lyrY + lyrH * 0.24f
        val lyrStep = (lyrH * 0.72f) / lyrWidths.size
        lyrWidths.forEachIndexed { idx, frac ->
            val y = lyrStartY + idx * lyrStep
            val alpha = if (idx == 0) 0.72f else if (idx == lyrWidths.lastIndex) 0.2f else 0.46f
            drawPill(
                color = onSurfaceStrong.copy(alpha = alpha),
                x = pad + lyrPadX,
                y = y,
                w = leftW * frac,
                h = lyrH * 0.03f
            )
            drawPill(
                color = onSurfaceMuted.copy(alpha = alpha * 0.65f),
                x = pad + lyrPadX,
                y = y + lyrH * 0.046f,
                w = leftW * (frac * 0.85f),
                h = lyrH * 0.018f
            )
        }

        drawRoundRect(
            color = cardBg,
            topLeft = Offset(rightX, bodyY),
            size = Size(rightW, bodyH),
            cornerRadius = CornerRadius(cardRadius, cardRadius)
        )
        val qPadX = rightW * 0.06f
        val qHeaderTop = bodyY + bodyH * 0.028f
        val qHeaderH = bodyH * 0.072f
        val qHeaderCy = qHeaderTop + qHeaderH / 2f
        val qIconR = qHeaderH * 0.38f
        drawCircle(
            color = if (selected) accent.copy(alpha = 0.28f) else headerPillBg,
            radius = qIconR,
            center = Offset(rightX + qPadX + qIconR, qHeaderCy)
        )
        val qTextX = rightX + qPadX + qIconR * 2f + rightW * 0.04f
        drawPill(
            color = onSurfaceStrong,
            x = qTextX,
            y = qHeaderTop + qHeaderH * 0.16f,
            w = rightW * 0.28f,
            h = qHeaderH * 0.28f
        )
        drawPill(
            color = onSurfaceMuted,
            x = qTextX,
            y = qHeaderTop + qHeaderH * 0.58f,
            w = rightW * 0.18f,
            h = qHeaderH * 0.2f
        )
        val qBtnS = qHeaderH * 0.62f
        val qBtnGap = rightW * 0.02f
        val qBtnsStartX = rightX + rightW - qPadX - (qBtnS * 3f + qBtnGap * 2f)
        for (i in 0..2) {
            drawRoundRect(
                color = headerPillBg,
                topLeft = Offset(qBtnsStartX + i * (qBtnS + qBtnGap), qHeaderCy - qBtnS / 2f),
                size = Size(qBtnS, qBtnS),
                cornerRadius = CornerRadius(qBtnS * 0.3f, qBtnS * 0.3f)
            )
        }

        val rowCount = 7
        val qListY = qHeaderTop + qHeaderH + bodyH * 0.02f
        val qListH = (bodyY + bodyH - bodyH * 0.025f) - qListY
        val rowH = qListH / rowCount
        for (i in 0 until rowCount) {
            val ry = qListY + i * rowH
            val isActive = i == 2
            val innerH = rowH * 0.82f
            val innerY = ry + (rowH - innerH) / 2f

            if (isActive) {
                drawPill(
                    color = activeQueueBg,
                    x = rightX + qPadX * 0.5f,
                    y = innerY,
                    w = rightW - qPadX * 1.3f,
                    h = innerH
                )
            }

            val thumbS = innerH * 0.72f
            val thumbX = rightX + qPadX * 1.15f
            val thumbY = innerY + (innerH - thumbS) / 2f
            if (isActive) {
                drawCircle(
                    color = artTop.copy(alpha = 0.85f),
                    radius = thumbS / 2f,
                    center = Offset(thumbX + thumbS / 2f, thumbY + thumbS / 2f)
                )
            } else {
                drawRoundRect(
                    color = if (i % 2 == 0) artTop.copy(alpha = 0.55f) else onSurfaceMuted.copy(alpha = 0.45f),
                    topLeft = Offset(thumbX, thumbY),
                    size = Size(thumbS, thumbS),
                    cornerRadius = CornerRadius(thumbS * 0.22f, thumbS * 0.22f)
                )
            }

            val textX = thumbX + thumbS + rightW * 0.05f
            val maxTextW = rightW - (textX - rightX) - qPadX * 1.4f
            val fgMain = if (isActive) activeQueueFg else onSurfaceStrong
            val fgSub = if (isActive) activeQueueFg.copy(alpha = 0.65f) else onSurfaceMuted
            drawPill(
                color = fgMain,
                x = textX,
                y = innerY + innerH * 0.26f,
                w = maxTextW * (0.58f + (i % 3) * 0.14f),
                h = innerH * 0.17f
            )
            drawPill(
                color = fgSub,
                x = textX,
                y = innerY + innerH * 0.58f,
                w = maxTextW * 0.44f,
                h = innerH * 0.12f
            )
        }

        drawPill(
            color = accent.copy(alpha = 0.68f),
            x = rightX + rightW - qPadX * 0.36f,
            y = qListY + rowH * 0.15f,
            w = rightW * 0.016f,
            h = qListH * 0.24f
        )

        if (selected) {
            drawRoundRect(
                color = borderColor,
                topLeft = Offset(0.5f, 0.5f),
                size = Size(w - 1f, h - 1f),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}

@Composable
private fun ImmersiveLayoutPreview(
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val topBg by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer.copy(alpha = 0.85f) else colors.surfaceContainerHighest,
        animationSpec = tween(220),
        label = "immTop"
    )
    val bottomBg by animateColorAsState(
        targetValue = if (selected) colors.secondaryContainer.copy(alpha = 0.75f) else colors.surfaceContainer,
        animationSpec = tween(220),
        label = "immBottom"
    )
    val accent by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.45f),
        animationSpec = tween(220),
        label = "immAccent"
    )
    val fgStrong = if (selected) colors.onPrimaryContainer else colors.onSurface.copy(alpha = 0.65f)
    val fgMuted = fgStrong.copy(alpha = 0.4f)
    val chipBg = fgStrong.copy(alpha = 0.14f)
    val artTop = if (selected) colors.primary.copy(alpha = 0.78f) else colors.onSurfaceVariant.copy(alpha = 0.36f)
    val artBottom = if (selected) colors.tertiary.copy(alpha = 0.7f) else colors.onSurfaceVariant.copy(alpha = 0.22f)
    val borderColor = if (selected) colors.outlineVariant.copy(alpha = 0.5f) else Color.Transparent

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
    ) {
        val w = size.width
        val h = size.height
        val pad = w * 0.022f

        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(bottomBg, topBg, bottomBg),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            ),
            size = size
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = if (selected) 0.28f else 0.08f), Color.Transparent),
                center = Offset(w * 0.24f, h * 0.35f),
                radius = w * 0.42f
            ),
            center = Offset(w * 0.24f, h * 0.35f),
            radius = w * 0.42f
        )

        val headerH = h * 0.068f
        val headerCy = pad + headerH / 2f
        val backR = headerH * 0.44f
        drawCircle(
            color = chipBg,
            radius = backR,
            center = Offset(pad + backR, headerCy)
        )
        drawPill(
            color = fgStrong,
            x = pad + backR * 2f + w * 0.012f,
            y = headerCy - headerH * 0.2f,
            w = w * 0.088f,
            h = headerH * 0.4f
        )

        val pillH = headerH * 0.82f
        val pillY = headerCy - pillH / 2f
        val pillGap = w * 0.008f
        val outerR = pillH * 0.48f
        val innerR = pillH * 0.12f
        var rx = w - pad

        val winW = w * 0.062f
        rx -= winW
        drawPill(color = chipBg, x = rx, y = pillY, w = winW, h = pillH)

        val smallGap = w * 0.0022f
        val queueW = w * 0.084f
        rx -= pillGap + queueW
        drawGroupedSegment(chipBg, rx, pillY, queueW, pillH, innerR, outerR)

        val smallPillW = w * 0.025f
        rx -= smallGap + smallPillW
        drawGroupedSegment(chipBg, rx, pillY, smallPillW, pillH, innerR, innerR)
        rx -= smallGap + smallPillW
        drawGroupedSegment(chipBg, rx, pillY, smallPillW, pillH, outerR, innerR)

        val ambientW = w * 0.072f
        rx -= pillGap + ambientW
        drawPill(color = chipBg, x = rx, y = pillY, w = ambientW, h = pillH)

        val leftCenterX = w * 0.225f
        val leftColW = w * 0.36f
        val artSide = minOf(h * 0.42f, leftColW * 0.62f)
        val artX = leftCenterX - artSide / 2f
        val artY = h * 0.165f
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(artTop, artBottom),
                start = Offset(artX, artY),
                end = Offset(artX + artSide, artY + artSide)
            ),
            topLeft = Offset(artX, artY),
            size = Size(artSide, artSide),
            cornerRadius = CornerRadius(artSide * 0.09f, artSide * 0.09f)
        )

        val titleY = artY + artSide + h * 0.042f
        drawPill(color = fgStrong, x = leftCenterX - leftColW * 0.26f, y = titleY, w = leftColW * 0.52f, h = h * 0.032f)
        drawPill(color = fgStrong.copy(alpha = 0.7f), x = leftCenterX - leftColW * 0.08f, y = titleY + h * 0.052f, w = leftColW * 0.16f, h = h * 0.018f)
        drawPill(color = fgMuted, x = leftCenterX - leftColW * 0.16f, y = titleY + h * 0.084f, w = leftColW * 0.32f, h = h * 0.015f)

        val progW = leftColW * 0.94f
        val progX = leftCenterX - progW / 2f
        val progY = titleY + h * 0.132f
        val progH = h * 0.012f
        drawPill(color = fgMuted.copy(alpha = 0.4f), x = progX, y = progY, w = progW, h = progH)
        drawPill(color = accent, x = progX, y = progY, w = progW * 0.18f, h = progH)
        drawPill(color = fgMuted, x = progX, y = progY + h * 0.024f, w = progW * 0.08f, h = h * 0.013f)
        drawPill(color = fgMuted, x = progX + progW * 0.92f, y = progY + h * 0.024f, w = progW * 0.08f, h = h * 0.013f)
        drawPill(color = chipBg, x = leftCenterX - progW * 0.14f, y = progY + h * 0.018f, w = progW * 0.28f, h = h * 0.024f)

        val trCy = progY + h * 0.102f
        val playR = h * 0.048f
        val prevR = h * 0.03f
        val shufR = h * 0.023f
        val trGap = leftColW * 0.03f

        drawCircle(color = accent, radius = playR, center = Offset(leftCenterX, trCy))
        drawCircle(color = chipBg, radius = prevR, center = Offset(leftCenterX - playR - trGap - prevR, trCy))
        drawCircle(color = chipBg, radius = prevR, center = Offset(leftCenterX + playR + trGap + prevR, trCy))
        drawCircle(color = chipBg, radius = shufR, center = Offset(leftCenterX - playR - trGap * 2f - prevR * 2f - shufR, trCy))
        drawCircle(color = chipBg, radius = shufR, center = Offset(leftCenterX + playR + trGap * 2f + prevR * 2f + shufR, trCy))

        val botCy = trCy + h * 0.095f
        val favR = h * 0.027f
        val volTrackW = leftColW * 0.34f
        val rowTotalW = favR * 2f + leftColW * 0.06f + volTrackW
        val rowStartX = leftCenterX - rowTotalW / 2f
        drawCircle(color = accent, radius = favR, center = Offset(rowStartX + favR, botCy))
        val volX = rowStartX + favR * 2f + leftColW * 0.06f
        val volH = h * 0.028f
        drawPill(color = accent.copy(alpha = 0.85f), x = volX, y = botCy - volH / 2f, w = volTrackW * 0.88f, h = volH, radius = volH * 0.35f)
        drawPill(color = accent, x = volX + volTrackW * 0.91f, y = botCy - volH * 0.85f, w = w * 0.004f, h = volH * 1.7f)

        val lyrX = w * 0.435f
        val lyrMaxW = w * 0.42f
        val lyrLines = floatArrayOf(0.56f, 0.72f, 0.64f, 0.80f, 0.58f, 0.76f, 0.68f, 0.74f, 0.60f, 0.52f)
        val lyrTop = h * 0.145f
        val lyrBottom = h * 0.92f
        val step = (lyrBottom - lyrTop) / lyrLines.size
        lyrLines.forEachIndexed { idx, frac ->
            val y = lyrTop + idx * step
            val alpha = when (idx) {
                0 -> 0.88f
                1, 2 -> 0.56f
                else -> 0.38f
            }
            drawPill(
                color = fgStrong.copy(alpha = alpha),
                x = lyrX,
                y = y,
                w = lyrMaxW * frac,
                h = h * 0.024f
            )
            if (idx < lyrLines.lastIndex) {
                drawPill(
                    color = fgMuted.copy(alpha = alpha * 0.65f),
                    x = lyrX,
                    y = y + h * 0.034f,
                    w = lyrMaxW * (frac * 0.84f),
                    h = h * 0.013f
                )
            }
        }

        val fabR = h * 0.024f
        val fabY = h - pad - fabR
        drawCircle(color = chipBg, radius = fabR, center = Offset(w - pad - fabR, fabY))
        drawCircle(color = chipBg, radius = fabR, center = Offset(w - pad - fabR * 3.4f, fabY))

        if (selected) {
            drawRoundRect(
                color = borderColor,
                topLeft = Offset(0.5f, 0.5f),
                size = Size(w - 1f, h - 1f),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}

@Composable
private fun PlayerLayoutOptionRow(
    mode: PlayerLayoutMode,
    title: String,
    description: String,
    selected: Boolean,
    shape: Shape,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val containerColor by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer else colors.surfaceContainer,
        animationSpec = tween(220),
        label = "optionBg"
    )
    val titleColor by animateColorAsState(
        targetValue = if (selected) colors.onPrimaryContainer else colors.onSurface,
        animationSpec = tween(220),
        label = "optionTitle"
    )
    val descColor by animateColorAsState(
        targetValue = if (selected) colors.onPrimaryContainer.copy(alpha = 0.8f) else colors.onSurfaceVariant,
        animationSpec = tween(220),
        label = "optionDesc"
    )

    Surface(
        shape = shape,
        color = containerColor,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            PlayerLayoutGlyph(
                mode = mode,
                selected = selected
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = titleColor
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = descColor
                )
            }

            if (selected) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(colors.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_rounded_check),
                        contentDescription = null,
                        tint = colors.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerLayoutGlyph(
    mode: PlayerLayoutMode,
    selected: Boolean
) {
    val colors = MaterialTheme.colorScheme
    val outerBg = if (selected) colors.primary.copy(alpha = 0.22f) else colors.surfaceContainerHighest
    val innerBlock = if (selected) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.55f)
    val subtleBlock = if (selected) colors.primary.copy(alpha = 0.55f) else colors.onSurfaceVariant.copy(alpha = 0.3f)

    Canvas(
        modifier = Modifier
            .size(width = 52.dp, height = 34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(outerBg)
    ) {
        val w = size.width
        val h = size.height
        val pad = w * 0.08f
        val gap = w * 0.06f
        val r = 3.dp.toPx()

        when (mode) {
            PlayerLayoutMode.CLASSIC -> {
                val leftW = (w - pad * 2f - gap) * 0.72f
                val rightW = (w - pad * 2f - gap) - leftW
                val topH = (h - pad * 2f - gap) * 0.42f
                val botH = (h - pad * 2f - gap) - topH
                drawPill(innerBlock, pad, pad, leftW, topH, r)
                drawPill(subtleBlock, pad, pad + topH + gap, leftW, botH, r)
                drawPill(subtleBlock, pad + leftW + gap, pad, rightW, h - pad * 2f, r)
            }
            PlayerLayoutMode.IMMERSIVE -> {
                val artS = minOf((w - pad * 2f - gap) * 0.4f, h * 0.44f)
                val artX = pad + ((w - pad * 2f) * 0.38f - artS) / 2f
                drawPill(innerBlock, artX, pad + h * 0.06f, artS, artS, r)
                val ctrlY = pad + h * 0.06f + artS + gap * 0.7f
                drawPill(innerBlock, artX - artS * 0.1f, ctrlY, artS * 1.2f, h * 0.1f, r)
                val lyrX = w * 0.48f
                val lyrW = w - pad - lyrX
                for (i in 0..3) {
                    val y = pad + h * 0.1f + i * (h * 0.18f)
                    drawPill(subtleBlock, lyrX, y, lyrW * (if (i % 2 == 0) 0.9f else 0.7f), h * 0.09f, r)
                }
            }
        }
    }
}
