// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.components.dialogs

import com.kayoi.pixelplayerdesktop.presentation.components.*

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

import com.kayoi.pixelplayerdesktop.data.model.QuickAccessItem
import com.kayoi.pixelplayerdesktop.generated.resources.*

@Composable
fun QuickAccessLimitDialog(
    onDismiss: () -> Unit,
    onManageQuickAccess: () -> Unit,
    maxLimit: Int = QuickAccessItem.MAX_PINNED_CUSTOM_ITEMS
) {
    TrackDialogInput()
    val colors = MaterialTheme.colorScheme

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                painter = painterResource(Res.drawable.ic_rounded_push_pin),
                contentDescription = null,
                tint = colors.primary
            )
        },
        title = {
            Text(
                text = stringResource(Res.string.quick_access_limit_title),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = stringResource(Res.string.quick_access_limit_message, maxLimit)
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    onManageQuickAccess()
                }
            ) {
                Text(stringResource(Res.string.quick_access_manage))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.action_ok))
            }
        }
    )
}
