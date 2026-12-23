// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.components.dialogs

import java.text.DateFormat
import java.util.Date

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kayoi.pixelplayerdesktop.domain.model.CrashReport
import com.kayoi.pixelplayerdesktop.generated.resources.Res
import com.kayoi.pixelplayerdesktop.generated.resources.crash_action_close
import com.kayoi.pixelplayerdesktop.generated.resources.crash_action_copy
import com.kayoi.pixelplayerdesktop.generated.resources.crash_copied_to_clipboard
import com.kayoi.pixelplayerdesktop.generated.resources.crash_recovery_details_title
import com.kayoi.pixelplayerdesktop.generated.resources.crash_recovery_subtitle
import com.kayoi.pixelplayerdesktop.generated.resources.crash_recovery_title
import com.kayoi.pixelplayerdesktop.generated.resources.ic_outlined_content_copy
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_check
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_warning
import com.kayoi.pixelplayerdesktop.presentation.components.TrackDialogInput
import com.kayoi.pixelplayerdesktop.utils.system.ClipboardUtils
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun CrashRecoveryDialog(
    crash: CrashReport,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    TrackDialogInput()
    val colors = MaterialTheme.colorScheme
    var copied by remember(crash) { mutableStateOf(false) }

    val fullReport = remember(crash) {
        buildString {
            append("Time: ")
                .append(
                    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.MEDIUM)
                        .format(Date(crash.timestampMs))
                )
                .append("\n")
            append("App version: ").append(crash.appVersion).append("\n")
            append("OS: ").append(crash.osName).append(" ").append(crash.osVersion).append("\n")
            append("Error: ").append(crash.throwableClass).append("\n")
            crash.message?.let { append("Message: ").append(it).append("\n") }
            append("\nStack trace:\n")
            append(crash.stackTrace)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier.width(580.dp),
        icon = {
            Surface(
                shape = CircleShape,
                color = colors.errorContainer,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_rounded_warning),
                        contentDescription = null,
                        tint = colors.onErrorContainer,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        },
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(Res.string.crash_recovery_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = stringResource(Res.string.crash_recovery_subtitle),
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        text = {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.surfaceContainerHighest.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(Res.string.crash_recovery_details_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary
                    )
                    Text(
                        text = fullReport,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        ),
                        color = colors.onSurface
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    ClipboardUtils.copy(fullReport)
                    copied = true
                },
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.height(44.dp)
            ) {
                Icon(
                    painter = painterResource(
                        if (copied) Res.drawable.ic_rounded_check
                        else Res.drawable.ic_outlined_content_copy
                    ),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        if (copied) Res.string.crash_copied_to_clipboard
                        else Res.string.crash_action_copy
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.height(44.dp)
            ) {
                Text(
                    text = stringResource(Res.string.crash_action_close),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    )
}
