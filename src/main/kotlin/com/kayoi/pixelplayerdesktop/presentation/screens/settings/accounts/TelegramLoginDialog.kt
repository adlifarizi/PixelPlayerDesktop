package com.kayoi.pixelplayerdesktop.presentation.screens.settings.accounts

import com.kayoi.pixelplayerdesktop.generated.resources.ic_jellyfin
import com.kayoi.pixelplayerdesktop.generated.resources.ic_navidrome
import com.kayoi.pixelplayerdesktop.generated.resources.ic_telegram
import com.kayoi.pixelplayerdesktop.generated.resources.Res
import com.kayoi.pixelplayerdesktop.generated.resources.ic_automirrored_rounded_logout
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_graphic_eq
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_refresh
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_sync
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_warning
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.kayoi.pixelplayerdesktop.BuildConfig
import com.kayoi.pixelplayerdesktop.data.network.listenbrainz.model.ListenBrainzAccountState
import com.kayoi.pixelplayerdesktop.domain.repository.JellyfinRepository
import com.kayoi.pixelplayerdesktop.domain.repository.ListenBrainzRepository
import com.kayoi.pixelplayerdesktop.domain.repository.NavidromeRepository
import com.kayoi.pixelplayerdesktop.domain.repository.SettingsRepository
import com.kayoi.pixelplayerdesktop.domain.repository.TelegramAuthState
import com.kayoi.pixelplayerdesktop.domain.repository.TelegramRepository
import com.kayoi.pixelplayerdesktop.presentation.components.ExpressiveCircularProgressIndicator
import com.kayoi.pixelplayerdesktop.presentation.components.TrackDialogInput
import com.kayoi.pixelplayerdesktop.presentation.components.trackInputFocus
import com.kayoi.pixelplayerdesktop.presentation.viewmodel.PlaybackStateHolder
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

import com.kayoi.pixelplayerdesktop.presentation.screens.settings.TELEGRAM_COUNTRIES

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

    fun submitAction() {
        if (!canSubmit) return
        errorMessage = null
        when (authState) {
            is TelegramAuthState.Disconnected, is TelegramAuthState.Error -> {
                val parsedId = apiId.trim().toIntOrNull()
                if (parsedId == null || apiHash.isBlank()) {
                    errorMessage = "Enter a valid API ID and API Hash"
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
                text = "Connect to Telegram",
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
                                            text = "Connecting to Telegram...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "Enter your Telegram API credentials from my.telegram.org.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedTextField(
                                        value = apiId,
                                        onValueChange = { apiId = it; errorMessage = null },
                                        label = { Text("API ID") },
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
                                        label = { Text("API Hash") },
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
                                    text = "Enter your phone number to receive a verification code.",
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
                                        DropdownMenu(
                                            expanded = countryPickerExpanded,
                                            onDismissRequest = { countryPickerExpanded = false }
                                        ) {
                                            OutlinedTextField(
                                                value = countrySearch,
                                                onValueChange = { countrySearch = it },
                                                label = { Text("Search country") },
                                                singleLine = true,
                                                shape = fieldShape,
                                                modifier = Modifier
                                                    .width(220.dp)
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                            val filtered = TELEGRAM_COUNTRIES.filter { (name, dial) ->
                                                countrySearch.isBlank() ||
                                                    name.contains(countrySearch, ignoreCase = true) ||
                                                    dial.contains(countrySearch)
                                            }
                                            Column(
                                                modifier = Modifier
                                                    .width(220.dp)
                                                    .heightIn(max = 200.dp)
                                                    .verticalScroll(rememberScrollState())
                                            ) {
                                                filtered.forEach { (name, dial) ->
                                                    DropdownMenuItem(
                                                        text = { Text("$name ($dial)") },
                                                        onClick = {
                                                            countryCode = dial
                                                            countryPickerExpanded = false
                                                            countrySearch = ""
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    OutlinedTextField(
                                        value = phone,
                                        onValueChange = { phone = it; errorMessage = null },
                                        label = { Text("Phone Number") },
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
                                    text = "Enter the verification code sent to your Telegram app.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = code,
                                    onValueChange = { code = it; errorMessage = null },
                                    label = { Text("Verification Code") },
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
                                    text = "Two-step verification is enabled. Enter your password.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = password,
                                    onValueChange = { password = it; errorMessage = null },
                                    label = { Text("2FA Password") },
                                    singleLine = true,
                                    enabled = !isLoading,
                                    isError = errorMessage != null,
                                    shape = fieldShape,
                                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        TextButton(onClick = { passwordVisible = !passwordVisible }) {
                                            Text(if (passwordVisible) "Hide" else "Show")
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
                                    text = "Connected as ${state.displayName}",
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
                Text(if (authState is TelegramAuthState.Disconnected) "Start" else "Submit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isLoading) {
                Text("Cancel")
            }
        }
    )
}


