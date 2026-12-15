// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.settings.about

import com.kayoi.pixelplayerdesktop.presentation.screens.settings.*

import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import java.net.HttpURLConnection
import java.net.URI

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.skia.Image as SkiaImage

import com.kayoi.pixelplayerdesktop.BuildConfig
import com.kayoi.pixelplayerdesktop.domain.model.UpdateCheckResult
import com.kayoi.pixelplayerdesktop.generated.resources.Res
import com.kayoi.pixelplayerdesktop.generated.resources.ic_app_logo
import com.kayoi.pixelplayerdesktop.generated.resources.ic_automirrored_rounded_open_in_new
import com.kayoi.pixelplayerdesktop.generated.resources.ic_github
import com.kayoi.pixelplayerdesktop.generated.resources.ic_outlined_cloud_download
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_auto_awesome
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_balance
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_check_circle
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_chevron_right
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_palette
import com.kayoi.pixelplayerdesktop.presentation.components.ExpressiveCircularProgressIndicator
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_public
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_refresh
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_system_update
import com.kayoi.pixelplayerdesktop.generated.resources.ic_telegram
import com.kayoi.pixelplayerdesktop.presentation.components.dialogs.AppUpdateDialog
import com.kayoi.pixelplayerdesktop.presentation.components.ExpressiveSwitch
import com.kayoi.pixelplayerdesktop.presentation.viewmodel.PlayerViewModel
import com.kayoi.pixelplayerdesktop.utils.system.BrowserUtils

private data class ProjectLink(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: DrawableResource,
    val url: String
)

private data class Contributor(
    val id: String,
    val displayName: String,
    val role: String,
    val detail: String,
    val badge: String,
    val avatarUrl: String,
    val githubUrl: String? = null,
    val telegramUrl: String? = null
)

private val MaintainersList = listOf(
    Contributor(
        id = "adlifarizi",
        displayName = "@adlifarizi",
        role = "Desktop Maintainer",
        detail = "Maintains PixelPlayer Desktop. GitHub and Telegram: @adlifarizi.",
        badge = "Desktop app",
        avatarUrl = "https://github.com/adlifarizi.png",
        githubUrl = "https://github.com/adlifarizi",
        telegramUrl = "https://t.me/adlifarizi"
    ),
    Contributor(
        id = "theovilardo",
        displayName = "@theovilardo",
        role = "Author / Original Creator",
        detail = "Author and creator of the original Google Play PixelPlayer app.",
        badge = "Original app",
        avatarUrl = "https://github.com/theovilardo.png",
        githubUrl = "https://github.com/theovilardo"
    )
)

@Composable
private fun projectLinks(): List<ProjectLink> = listOf(
    ProjectLink(
        id = "source",
        title = stringResource(Res.string.about_source_code_title),
        subtitle = "github.com/adlifarizi/PixelPlayerDesktop",
        icon = Res.drawable.ic_github,
        url = "https://github.com/adlifarizi/PixelPlayerDesktop"
    ),
    ProjectLink(
        id = "licenses",
        title = stringResource(Res.string.about_licenses_title),
        subtitle = stringResource(Res.string.about_licenses_subtitle),
        icon = Res.drawable.ic_rounded_balance,
        url = ""
    )
)

private val avatarMemoryCache = mutableMapOf<String, ImageBitmap>()
private var contributorsMemoryCache: List<Contributor>? = null

private val githubJson = Json {
    ignoreUnknownKeys = true
}

@Serializable
private data class GitHubContributorResponse(
    val id: Long,
    val login: String,
    @SerialName("avatar_url")
    val avatarUrl: String,
    @SerialName("html_url")
    val htmlUrl: String,
    val contributions: Int
)

private suspend fun fetchGitHubContributors(): List<Contributor> {
    contributorsMemoryCache?.let { return it }
    return withContext(Dispatchers.IO) {
        runCatching {
            val uri = URI("https://api.github.com/repos/adlifarizi/PixelPlayerDesktop/contributors")
            val connection = uri.toURL().openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 5000
            connection.readTimeout = 5000
            connection.setRequestProperty("User-Agent", "PixelPlayerDesktop")
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val parsed = githubJson.decodeFromString<List<GitHubContributorResponse>>(body)
            val contributors = parsed
                .filterNot { it.login.equals("adlifarizi", ignoreCase = true) }
                .map { item ->
                Contributor(
                    id = item.id.toString(),
                    displayName = "@${item.login}",
                    role = getString(Res.string.about_role_contributor),
                    detail = "",
                    badge = if (item.contributions == 1) getString(Res.string.about_contributions_one) else getString(Res.string.about_contributions_other, item.contributions),
                    avatarUrl = item.avatarUrl,
                    githubUrl = item.htmlUrl
                )
            }
            contributorsMemoryCache = contributors
            contributors
        }.getOrDefault(emptyList())
    }
}

private suspend fun fetchAvatarBitmap(url: String): ImageBitmap? {
    avatarMemoryCache[url]?.let { return it }
    return withContext(Dispatchers.IO) {
        runCatching {
            val uri = URI(url)
            val connection = uri.toURL().openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 4000
            connection.readTimeout = 4000
            connection.setRequestProperty("User-Agent", "PixelPlayerDesktop")
            val bytes = connection.inputStream.use { it.readBytes() }
            val bitmap = SkiaImage.makeFromEncoded(bytes).toComposeImageBitmap()
            avatarMemoryCache[url] = bitmap
            bitmap
        }.getOrNull()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutSectionContent(
    viewModel: PlayerViewModel? = null,
    onOpenLicenses: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val updateHolder = viewModel?.updateStateHolder

    val checkResult = updateHolder?.checkResult?.collectAsState()?.value ?: UpdateCheckResult.Idle
    val availableRelease = updateHolder?.availableRelease?.collectAsState()?.value
    val checkUpdatesOnStartup = updateHolder?.checkUpdatesOnStartup?.collectAsState()?.value ?: true

    var showManualDialog by remember { mutableStateOf(false) }

    if (showManualDialog && availableRelease != null) {
        updateHolder.let { holder ->
            AppUpdateDialog(
                release = availableRelease,
                onDismiss = { skipThisVersion ->
                    holder.dismissUpdateDialog(skipThisVersion)
                    showManualDialog = false
                },
                onOpenRelease = { url ->
                    holder.openReleasePage(url)
                }
            )
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.primaryContainer
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_app_logo),
                            contentDescription = null,
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier
                                .padding(14.dp)
                                .size(36.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(Res.string.about_app_name),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface
                        )
                        Text(
                            text = stringResource(Res.string.about_tagline),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = colors.tertiaryContainer
                ) {
                    Text(
                        text = stringResource(Res.string.about_version, BuildConfig.APP_VERSION_NAME),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onTertiaryContainer
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val signals = listOf(
                        stringResource(Res.string.about_pill_open_source) to Res.drawable.ic_rounded_public,
                        stringResource(Res.string.about_pill_community_first) to Res.drawable.ic_rounded_auto_awesome,
                        stringResource(Res.string.about_pill_material3) to Res.drawable.ic_rounded_palette
                    )
                    signals.forEach { (label, icon) ->
                        Surface(
                            shape = CircleShape,
                            color = colors.surfaceContainerHigh.copy(alpha = 0.9f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(icon),
                                    contentDescription = null,
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        SettingsSubsection(title = stringResource(Res.string.about_section_updates)) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Surface(
                    shape = getGroupShape(0, 2),
                    color = colors.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (checkResult is UpdateCheckResult.UpdateAvailable) {
                                showManualDialog = true
                            } else if (checkResult !is UpdateCheckResult.Checking) {
                                updateHolder?.checkForUpdates()
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.primaryContainer
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_rounded_system_update),
                                contentDescription = null,
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier
                                    .padding(10.dp)
                                    .size(22.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = stringResource(Res.string.about_check_updates_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface
                            )
                            val subtitle = when (checkResult) {
                                is UpdateCheckResult.Checking -> stringResource(Res.string.about_updates_checking)
                                is UpdateCheckResult.UpdateAvailable -> stringResource(Res.string.about_updates_available, checkResult.release.versionTag)
                                is UpdateCheckResult.UpToDate -> stringResource(Res.string.about_updates_up_to_date, checkResult.currentVersion)
                                is UpdateCheckResult.Error -> stringResource(Res.string.about_updates_error, checkResult.message)
                                is UpdateCheckResult.Idle -> stringResource(Res.string.about_updates_idle, BuildConfig.APP_VERSION_NAME)
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (checkResult is UpdateCheckResult.UpdateAvailable) colors.primary else colors.onSurfaceVariant
                            )
                        }

                        when (checkResult) {
                            is UpdateCheckResult.Checking -> {
                                ExpressiveCircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.primary
                                )
                            }
                            is UpdateCheckResult.UpdateAvailable -> {
                                Button(
                                    onClick = { showManualDialog = true },
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Text(stringResource(Res.string.about_update_button))
                                }
                            }
                            is UpdateCheckResult.UpToDate -> {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_rounded_check_circle),
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            else -> {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_rounded_refresh),
                                    contentDescription = null,
                                    tint = colors.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = getGroupShape(1, 2),
                    color = colors.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { updateHolder?.setCheckUpdatesOnStartup(!checkUpdatesOnStartup) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.primaryContainer
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_outlined_cloud_download),
                                contentDescription = null,
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier
                                    .padding(10.dp)
                                    .size(22.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = stringResource(Res.string.about_check_startup_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface
                            )
                            Text(
                                text = stringResource(Res.string.about_check_startup_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }

                        ExpressiveSwitch(
                            checked = checkUpdatesOnStartup,
                            onCheckedChange = { updateHolder?.setCheckUpdatesOnStartup(it) }
                        )
                    }
                }
            }
        }

        SettingsSubsection(title = stringResource(Res.string.about_section_project)) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                val links = projectLinks()
                links.forEachIndexed { index, link ->
                    Surface(
                        shape = getGroupShape(index, links.size),
                        color = colors.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (link.id == "licenses") {
                                    onOpenLicenses()
                                } else {
                                    BrowserUtils.openBrowser(link.url)
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colors.primaryContainer
                            ) {
                                Icon(
                                    painter = painterResource(link.icon),
                                    contentDescription = null,
                                    tint = colors.onPrimaryContainer,
                                    modifier = Modifier
                                        .padding(10.dp)
                                        .size(22.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = link.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurface
                                )
                                Text(
                                    text = link.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant
                                )
                            }

                            val trailingIcon = if (link.id == "licenses") {
                                Res.drawable.ic_rounded_chevron_right
                            } else {
                                Res.drawable.ic_automirrored_rounded_open_in_new
                            }

                            Icon(
                                painter = painterResource(trailingIcon),
                                contentDescription = null,
                                tint = colors.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        SettingsSubsection(title = stringResource(Res.string.about_section_maintainers)) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                MaintainersList.forEachIndexed { index, contributor ->
                    ContributorCard(
                        contributor = contributor,
                        shape = getGroupShape(index, MaintainersList.size),
                        onOpenUrl = BrowserUtils::openBrowser
                    )
                }
            }
        }

        var openSourceContributors by remember { mutableStateOf(contributorsMemoryCache.orEmpty()) }
        var isLoadingContributors by remember { mutableStateOf(contributorsMemoryCache == null) }

        LaunchedEffect(Unit) {
            if (contributorsMemoryCache == null) {
                openSourceContributors = fetchGitHubContributors()
                isLoadingContributors = false
            }
        }

        SettingsSubsection(title = stringResource(Res.string.about_section_contributors)) {
            when {
                isLoadingContributors -> {
                    Surface(
                        shape = getGroupShape(0, 1),
                        color = colors.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ExpressiveCircularProgressIndicator(
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(Res.string.about_contributors_loading),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                }

                openSourceContributors.isEmpty() -> {
                    Surface(
                        shape = getGroupShape(0, 1),
                        color = colors.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(Res.string.about_contributors_error),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        openSourceContributors.forEachIndexed { index, contributor ->
                            ContributorCard(
                                contributor = contributor,
                                shape = getGroupShape(index, openSourceContributors.size),
                                onOpenUrl = BrowserUtils::openBrowser
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContributorCard(
    contributor: Contributor,
    shape: androidx.compose.ui.graphics.Shape,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    var avatarBitmap by remember(contributor.avatarUrl) { mutableStateOf(avatarMemoryCache[contributor.avatarUrl]) }

    LaunchedEffect(contributor.avatarUrl) {
        if (avatarBitmap == null) {
            avatarBitmap = fetchAvatarBitmap(contributor.avatarUrl)
        }
    }

    Surface(
        shape = shape,
        color = colors.surfaceContainer,
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = contributor.githubUrl != null) {
                contributor.githubUrl?.let(onOpenUrl)
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(48.dp),
                shape = CircleShape,
                color = colors.surfaceContainerHigh
            ) {
                if (avatarBitmap != null) {
                    Image(
                        bitmap = avatarBitmap!!,
                        contentDescription = contributor.displayName,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    val initial = contributor.displayName.removePrefix("@").firstOrNull()?.uppercase() ?: "?"
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initial,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = contributor.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface
                )
                Text(
                    text = contributor.role,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = colors.primary
                )
                if (contributor.detail.isNotBlank()) {
                    Text(
                        text = contributor.detail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        lineHeight = 20.sp
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = colors.secondaryContainer,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text(
                        text = contributor.badge,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSecondaryContainer
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (contributor.githubUrl != null) {
                    IconButton(
                        onClick = { onOpenUrl(contributor.githubUrl) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_github),
                            contentDescription = stringResource(Res.string.about_github_profile_cd),
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (contributor.telegramUrl != null) {
                    IconButton(
                        onClick = { onOpenUrl(contributor.telegramUrl) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_telegram),
                            contentDescription = stringResource(Res.string.about_telegram_profile_cd),
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
