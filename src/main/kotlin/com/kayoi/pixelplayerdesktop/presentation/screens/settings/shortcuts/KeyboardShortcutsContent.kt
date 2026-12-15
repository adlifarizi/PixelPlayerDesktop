// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.settings.shortcuts

import com.kayoi.pixelplayerdesktop.presentation.screens.settings.*

import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

data class ShortcutItem(
    val titleRes: StringResource,
    val descriptionRes: StringResource? = null,
    val keyCombos: List<List<String>>
)

data class ShortcutCategory(
    val categoryNameRes: StringResource,
    val items: List<ShortcutItem>
)

private val isMacOs = System.getProperty("os.name")?.lowercase()?.contains("mac") == true
private val modKey = if (isMacOs) "⌘" else "Ctrl"

val defaultShortcutCategories = listOf(
    ShortcutCategory(
        categoryNameRes = Res.string.shortcut_cat_playback,
        items = listOf(
            ShortcutItem(
                titleRes = Res.string.shortcut_play_pause_title,
                descriptionRes = Res.string.shortcut_play_pause_desc,
                keyCombos = listOf(listOf("Space"))
            ),
            ShortcutItem(
                titleRes = Res.string.shortcut_next_track_title,
                descriptionRes = Res.string.shortcut_next_track_desc,
                keyCombos = listOf(listOf(modKey, "→"))
            ),
            ShortcutItem(
                titleRes = Res.string.shortcut_prev_track_title,
                descriptionRes = Res.string.shortcut_prev_track_desc,
                keyCombos = listOf(listOf(modKey, "←"))
            ),
            ShortcutItem(
                titleRes = Res.string.shortcut_seek_fwd_title,
                descriptionRes = Res.string.shortcut_seek_fwd_desc,
                keyCombos = listOf(listOf("→"))
            ),
            ShortcutItem(
                titleRes = Res.string.shortcut_seek_bwd_title,
                descriptionRes = Res.string.shortcut_seek_bwd_desc,
                keyCombos = listOf(listOf("←"))
            ),
            ShortcutItem(
                titleRes = Res.string.shortcut_shuffle_title,
                descriptionRes = Res.string.shortcut_shuffle_desc,
                keyCombos = listOf(listOf(modKey, "S"))
            ),
            ShortcutItem(
                titleRes = Res.string.shortcut_repeat_title,
                descriptionRes = Res.string.shortcut_repeat_desc,
                keyCombos = listOf(listOf(modKey, "R"))
            ),
            ShortcutItem(
                titleRes = Res.string.shortcut_favorite_title,
                descriptionRes = Res.string.shortcut_favorite_desc,
                keyCombos = listOf(listOf("L"))
            )
        )
    ),
    ShortcutCategory(
        categoryNameRes = Res.string.shortcut_cat_volume,
        items = listOf(
            ShortcutItem(
                titleRes = Res.string.shortcut_vol_up_title,
                descriptionRes = Res.string.shortcut_vol_up_desc,
                keyCombos = listOf(listOf(modKey, "↑"))
            ),
            ShortcutItem(
                titleRes = Res.string.shortcut_vol_down_title,
                descriptionRes = Res.string.shortcut_vol_down_desc,
                keyCombos = listOf(listOf(modKey, "↓"))
            ),
            ShortcutItem(
                titleRes = Res.string.shortcut_mute_title,
                descriptionRes = Res.string.shortcut_mute_desc,
                keyCombos = listOf(listOf("M"))
            )
        )
    ),
    ShortcutCategory(
        categoryNameRes = Res.string.shortcut_cat_navigation,
        items = listOf(
            ShortcutItem(
                titleRes = Res.string.shortcut_search_title,
                descriptionRes = Res.string.shortcut_search_desc,
                keyCombos = listOf(listOf(modKey, "K"))
            ),
            ShortcutItem(
                titleRes = Res.string.shortcut_queue_title,
                descriptionRes = Res.string.shortcut_queue_desc,
                keyCombos = listOf(listOf(modKey, "Q"), listOf("Alt", "Q"))
            ),
            ShortcutItem(
                titleRes = Res.string.shortcut_fullscreen_title,
                descriptionRes = Res.string.shortcut_fullscreen_desc,
                keyCombos = listOf(listOf("F11"))
            ),
            ShortcutItem(
                titleRes = Res.string.shortcut_back_title,
                descriptionRes = Res.string.shortcut_back_desc,
                keyCombos = listOf(listOf("Alt", "←"), listOf("Esc"))
            ),
            ShortcutItem(
                titleRes = Res.string.shortcut_fwd_title,
                descriptionRes = Res.string.shortcut_fwd_desc,
                keyCombos = listOf(listOf("Alt", "→"))
            ),
            ShortcutItem(
                titleRes = Res.string.shortcut_mini_player_title,
                descriptionRes = Res.string.shortcut_mini_player_desc,
                keyCombos = listOf(listOf(modKey, "Shift", "M"))
            ),
            ShortcutItem(
                titleRes = Res.string.shortcut_cheatsheet_title,
                descriptionRes = Res.string.shortcut_cheatsheet_desc,
                keyCombos = listOf(listOf(modKey, "/"), listOf("F1"))
            ),
            ShortcutItem(
                titleRes = Res.string.shortcut_zoom_in_title,
                descriptionRes = Res.string.shortcut_zoom_in_desc,
                keyCombos = listOf(listOf(modKey, "+"))
            ),
            ShortcutItem(
                titleRes = Res.string.shortcut_zoom_out_title,
                descriptionRes = Res.string.shortcut_zoom_out_desc,
                keyCombos = listOf(listOf(modKey, "-"))
            ),
            ShortcutItem(
                titleRes = Res.string.shortcut_reset_zoom_title,
                descriptionRes = Res.string.shortcut_reset_zoom_desc,
                keyCombos = listOf(listOf(modKey, "0"))
            )
        )
    )
)

@Composable
fun KeyCap(
    text: String,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = colors.surfaceContainerHighest,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.7f)),
        shadowElevation = 1.dp,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace
                ),
                color = colors.onSurface
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShortcutRow(
    item: ShortcutItem,
    shape: Shape = RoundedCornerShape(12.dp)
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = shape,
        color = colors.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 16.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = stringResource(item.titleRes),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface
                )
                if (item.descriptionRes != null) {
                    Text(
                        text = stringResource(item.descriptionRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item.keyCombos.forEachIndexed { comboIndex, combo ->
                    if (comboIndex > 0) {
                        Text(
                            text = stringResource(Res.string.shortcut_or),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier
                                .align(Alignment.CenterVertically)
                                .padding(horizontal = 2.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.align(Alignment.CenterVertically),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        combo.forEachIndexed { keyIndex, key ->
                            if (keyIndex > 0) {
                                Text(
                                    text = "+",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSurfaceVariant
                                )
                            }
                            KeyCap(text = key)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ShortcutGroup(
    category: ShortcutCategory
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = stringResource(category.categoryNameRes).uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = colors.primary,
            modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 2.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp)),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            category.items.forEachIndexed { index, item ->
                ShortcutRow(
                    item = item,
                    shape = getGroupShape(index, category.items.size)
                )
            }
        }
    }
}

@Composable
fun KeyboardShortcutsContent(
    modifier: Modifier = Modifier,
    categories: List<ShortcutCategory> = defaultShortcutCategories
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        categories.forEach { category ->
            ShortcutGroup(category = category)
        }
    }
}
