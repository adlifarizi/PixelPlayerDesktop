// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HeaderControlButton(
    onClick: () -> Unit,
    shape: Shape,
    colors: IconButtonColors,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    // Material3 applies a minimum interactive size inside the fixed header control, which shifts
    // the drawn surface by a pixel at fractional display densities. Suppress it so header buttons
    // share the queue and window-control bounds.
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
        FilledIconButton(
            onClick = onClick,
            modifier = modifier.size(HeaderControlHeight),
            shape = shape,
            colors = colors,
            content = content
        )
    }
}
