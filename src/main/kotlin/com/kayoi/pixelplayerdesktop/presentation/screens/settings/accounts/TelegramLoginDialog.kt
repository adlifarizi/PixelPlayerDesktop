// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.settings.accounts

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

import com.kayoi.pixelplayerdesktop.BuildConfig
import com.kayoi.pixelplayerdesktop.domain.repository.TelegramAuthState
import com.kayoi.pixelplayerdesktop.generated.resources.*
import com.kayoi.pixelplayerdesktop.presentation.components.ExpressiveCircularProgressIndicator

@Composable
internal fun TelegramLoginDialog(
    authState: TelegramAuthState,
    onDismiss: () -> Unit,
    onStartAuth: (Int, String) -> Unit,
    onSubmitPhone: suspend (String) -> Result<Unit>,
    onSubmitCode: suspend (String) -> Result<Unit>,
    onSubmitPassword: suspend (String) -> Result<Unit>
) {
    val scope = rememberCoroutineScope()
    var apiId by remember { mutableStateOf("") }
    var apiHash by remember { mutableStateOf("") }
    var countryCode by remember { mutableStateOf("+1") }
    var countryPickerExpanded by remember { mutableStateOf(false) }
    var countrySearch by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val hasBuiltInCredentials = BuildConfig.TELEGRAM_API_ID != 0 && BuildConfig.TELEGRAM_API_HASH.isNotBlank()

    LaunchedEffect(authState) {
        isLoading = false
        if (authState is TelegramAuthState.Ready) {
            onDismiss()
        } else if (authState is TelegramAuthState.Error) {
            errorMessage = authState.message
        }
    }

    val canSubmit = !isLoading && when (authState) {
        is TelegramAuthState.Disconnected, is TelegramAuthState.Error ->
            !hasBuiltInCredentials && apiId.trim().toIntOrNull() != null && apiHash.isNotBlank()
        is TelegramAuthState.WaitPhoneNumber -> phone.trim().isNotEmpty()
        is TelegramAuthState.WaitCode -> code.trim().isNotEmpty()
        is TelegramAuthState.WaitPassword -> password.isNotEmpty()
        is TelegramAuthState.Ready -> true
    }

    val apiInvalidError = stringResource(Res.string.telegram_api_invalid)
    fun submitAction() {
        if (!canSubmit) return
        errorMessage = null
        when (authState) {
            is TelegramAuthState.Disconnected, is TelegramAuthState.Error -> {
                val parsedId = apiId.trim().toIntOrNull()
                if (parsedId == null || apiHash.isBlank()) {
                    errorMessage = apiInvalidError
                } else {
                    isLoading = true
                    onStartAuth(parsedId, apiHash.trim())
                }
            }
            is TelegramAuthState.WaitPhoneNumber -> scope.launch {
                isLoading = true
                val fullPhone = "${countryCode.trim()}${phone.trim()}"
                onSubmitPhone(fullPhone).onFailure {
                    isLoading = false
                    errorMessage = it.message
                }
            }
            is TelegramAuthState.WaitCode -> scope.launch {
                isLoading = true
                onSubmitCode(code.trim()).onFailure {
                    isLoading = false
                    errorMessage = it.message
                }
            }
            is TelegramAuthState.WaitPassword -> scope.launch {
                isLoading = true
                onSubmitPassword(password).onFailure {
                    isLoading = false
                    errorMessage = it.message
                }
            }
            is TelegramAuthState.Ready -> onDismiss()
        }
    }

    val fieldShape = RoundedCornerShape(14.dp)

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        shape = RoundedCornerShape(28.dp),
        icon = {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_telegram),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        },
        title = {
            Text(
                text = stringResource(Res.string.telegram_connect_title),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AnimatedContent(
                    targetState = authState,
                    transitionSpec = { fadeIn() togetherWith fadeOut() }
                ) { state ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        when (state) {
                            is TelegramAuthState.Disconnected, is TelegramAuthState.Error -> {
                                if (hasBuiltInCredentials) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        ExpressiveCircularProgressIndicator(modifier = Modifier.size(20.dp))
                                        Text(
                                            text = stringResource(Res.string.telegram_connecting),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    Text(
                                        text = stringResource(Res.string.telegram_api_prompt),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedTextField(
                                        value = apiId,
                                        onValueChange = { apiId = it; errorMessage = null },
                                        label = { Text(stringResource(Res.string.telegram_api_id_label)) },
                                        singleLine = true,
                                        enabled = !isLoading,
                                        isError = errorMessage != null,
                                        shape = fieldShape,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Number,
                                            imeAction = ImeAction.Next
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = apiHash,
                                        onValueChange = { apiHash = it; errorMessage = null },
                                        label = { Text(stringResource(Res.string.telegram_api_hash_label)) },
                                        singleLine = true,
                                        enabled = !isLoading,
                                        isError = errorMessage != null,
                                        shape = fieldShape,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = { submitAction() }),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            is TelegramAuthState.WaitPhoneNumber -> {
                                Text(
                                    text = stringResource(Res.string.telegram_phone_prompt),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(modifier = Modifier.padding(top = 6.dp)) {
                                        OutlinedButton(
                                            onClick = { countryPickerExpanded = true },
                                            enabled = !isLoading,
                                            shape = fieldShape,
                                            modifier = Modifier
                                                .width(96.dp)
                                                .heightIn(min = 56.dp)
                                        ) {
                                            Text(countryCode)
                                        }
                                        if (countryPickerExpanded) Popup(
                                            popupPositionProvider = remember {
                                                object : PopupPositionProvider {
                                                    override fun calculatePosition(
                                                        anchorBounds: IntRect,
                                                        windowSize: IntSize,
                                                        layoutDirection: LayoutDirection,
                                                        popupContentSize: IntSize
                                                    ): IntOffset {
                                                        val x = anchorBounds.left.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
                                                        val below = anchorBounds.bottom
                                                        val y = if (below + popupContentSize.height <= windowSize.height) {
                                                            below
                                                        } else {
                                                            (anchorBounds.top - popupContentSize.height).coerceAtLeast(0)
                                                        }
                                                        return IntOffset(x, y)
                                                    }
                                                }
                                            },
                                            onDismissRequest = { countryPickerExpanded = false },
                                            properties = PopupProperties(focusable = true)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainer,
                                                tonalElevation = 3.dp,
                                                shadowElevation = 3.dp
                                            ) {
                                                Column {
                                                    val searchFocusRequester = remember { FocusRequester() }
                                                    val filtered = TELEGRAM_COUNTRIES.filter { (name, dial) ->
                                                        countrySearch.isBlank() ||
                                                            name.contains(countrySearch, ignoreCase = true) ||
                                                            dial.contains(countrySearch)
                                                    }
                                                    var selectedIndex by remember(countrySearch) { mutableStateOf(-1) }
                                                    val listState = rememberLazyListState()
                                                    LaunchedEffect(Unit) { searchFocusRequester.requestFocus() }
                                                    LaunchedEffect(selectedIndex, filtered) {
                                                        if (selectedIndex >= 0 && listState.layoutInfo.visibleItemsInfo.none { it.index == selectedIndex }) {
                                                            listState.scrollToItem(selectedIndex)
                                                        }
                                                    }
                                                    OutlinedTextField(
                                                        value = countrySearch,
                                                        onValueChange = { countrySearch = it },
                                                        label = { Text(stringResource(Res.string.telegram_search_country)) },
                                                        singleLine = true,
                                                        shape = fieldShape,
                                                        modifier = Modifier
                                                            .width(220.dp)
                                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                                            .focusRequester(searchFocusRequester)
                                                            .onPreviewKeyEvent { event ->
                                                                if (event.type != KeyEventType.KeyDown) {
                                                                    false
                                                                } else when (event.key) {
                                                                    Key.DirectionDown -> {
                                                                        if (filtered.isNotEmpty()) {
                                                                            selectedIndex = (selectedIndex + 1).coerceAtMost(filtered.lastIndex)
                                                                        }
                                                                        true
                                                                    }
                                                                    Key.DirectionUp -> {
                                                                        if (filtered.isNotEmpty()) {
                                                                            selectedIndex = if (selectedIndex < 0) filtered.lastIndex else (selectedIndex - 1).coerceAtLeast(0)
                                                                        }
                                                                        true
                                                                    }
                                                                    Key.Enter, Key.NumPadEnter -> {
                                                                        filtered.getOrNull(selectedIndex)?.let { (_, dial) ->
                                                                            countryCode = dial
                                                                            countryPickerExpanded = false
                                                                            countrySearch = ""
                                                                        }
                                                                        true
                                                                    }
                                                                    else -> false
                                                                }
                                                            }
                                                    )
                                                    LazyColumn(
                                                        state = listState,
                                                        modifier = Modifier
                                                            .width(220.dp)
                                                            .height(minOf(filtered.size * 48, 200).dp)
                                                    ) {
                                                        itemsIndexed(filtered) { index, (name, dial) ->
                                                            DropdownMenuItem(
                                                                text = { Text("$name ($dial)") },
                                                                onClick = {
                                                                    countryCode = dial
                                                                    countryPickerExpanded = false
                                                                    countrySearch = ""
                                                                },
                                                                modifier = Modifier
                                                                    .background(
                                                                        if (index == selectedIndex) MaterialTheme.colorScheme.secondaryContainer
                                                                        else Color.Transparent
                                                                    )
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    OutlinedTextField(
                                        value = phone,
                                        onValueChange = { phone = it; errorMessage = null },
                                        label = { Text(stringResource(Res.string.telegram_phone_label)) },
                                        singleLine = true,
                                        enabled = !isLoading,
                                        isError = errorMessage != null,
                                        shape = fieldShape,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Phone,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(onDone = { submitAction() }),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            is TelegramAuthState.WaitCode -> {
                                Text(
                                    text = stringResource(Res.string.telegram_code_prompt),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = code,
                                    onValueChange = { code = it; errorMessage = null },
                                    label = { Text(stringResource(Res.string.telegram_code_label)) },
                                    singleLine = true,
                                    enabled = !isLoading,
                                    isError = errorMessage != null,
                                    shape = fieldShape,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(onDone = { submitAction() }),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            is TelegramAuthState.WaitPassword -> {
                                Text(
                                    text = stringResource(Res.string.telegram_2fa_prompt),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = password,
                                    onValueChange = { password = it; errorMessage = null },
                                    label = { Text(stringResource(Res.string.telegram_2fa_label)) },
                                    singleLine = true,
                                    enabled = !isLoading,
                                    isError = errorMessage != null,
                                    shape = fieldShape,
                                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        TextButton(onClick = { passwordVisible = !passwordVisible }) {
                                            Text(if (passwordVisible) stringResource(Res.string.account_login_hide) else stringResource(Res.string.account_login_show))
                                        }
                                    },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(onDone = { submitAction() }),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            is TelegramAuthState.Ready -> {
                                Text(
                                    text = stringResource(Res.string.account_telegram_connected_as, state.displayName),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
                errorMessage?.let { message ->
                    Text(
                        text = message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { submitAction() },
                enabled = canSubmit,
                shape = CircleShape
            ) {
                if (isLoading) {
                    ExpressiveCircularProgressIndicator(modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(if (authState is TelegramAuthState.Disconnected) stringResource(Res.string.action_start) else stringResource(Res.string.telegram_submit))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isLoading) {
                Text(stringResource(Res.string.action_cancel))
            }
        }
    )
}


