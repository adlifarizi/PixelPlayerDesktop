// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.settings.about

import com.kayoi.pixelplayerdesktop.presentation.screens.settings.*

import java.awt.Toolkit
import java.awt.datatransfer.StringSelection

import androidx.compose.foundation.background
import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

import com.kayoi.pixelplayerdesktop.generated.resources.Res
import com.kayoi.pixelplayerdesktop.generated.resources.ic_automirrored_rounded_article
import com.kayoi.pixelplayerdesktop.generated.resources.ic_automirrored_rounded_open_in_new
import com.kayoi.pixelplayerdesktop.generated.resources.ic_outlined_content_copy
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_balance
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_category
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_check
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_chevron_right
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_clear
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_close
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_code
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_computer
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_dataset
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_font_download
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_graphic_eq
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_palette
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_person
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_public
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_search
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_sort_by_alpha
import com.kayoi.pixelplayerdesktop.presentation.components.TrackDialogInput
import com.kayoi.pixelplayerdesktop.presentation.navigation.DesktopBackHandler
import com.kayoi.pixelplayerdesktop.utils.system.BrowserUtils

enum class LicenseCategory {
    ALL,
    CONTRIBUTORS,
    LIBRARIES,
    FONTS,
    RAW_NOTICE
}

internal enum class LicenseTab(
    val title: String,
    val icon: DrawableResource,
    val category: LicenseCategory
) {
    ALL("All", Res.drawable.ic_rounded_category, LicenseCategory.ALL),
    CONTRIBUTORS("Contributors", Res.drawable.ic_rounded_person, LicenseCategory.CONTRIBUTORS),
    LIBRARIES("Libraries", Res.drawable.ic_rounded_code, LicenseCategory.LIBRARIES),
    FONTS("Fonts", Res.drawable.ic_rounded_font_download, LicenseCategory.FONTS),
    RAW_NOTICE("Raw notice", Res.drawable.ic_automirrored_rounded_article, LicenseCategory.RAW_NOTICE)
}


data class LicenseNotice(
    val id: String,
    val name: String,
    val source: String,
    val licenseName: String,
    val section: String,
    val category: LicenseCategory
)

private val TableSeparatorRegex = Regex("^:?-{3,}:?$")

internal fun parseThirdPartyNotices(markdown: String): List<LicenseNotice> {
    val notices = mutableListOf<LicenseNotice>()
    var section = ""
    var inTable = false

    for (rawLine in markdown.lineSequence()) {
        val line = rawLine.trim()
        if (!line.startsWith("|")) {
            inTable = false
            when {
                line.startsWith("##") -> section = line.trimStart('#').trim()
                line.endsWith(":") && !line.startsWith("#") && line.length <= 60 ->
                    section = line.removeSuffix(":").trim()
            }
            continue
        }

        val cells = line.trim('|').split('|').map { it.replace("`", "").trim() }
        if (cells.all { TableSeparatorRegex.matches(it) }) continue
        if (!inTable) {
            inTable = true
            continue
        }
        if (cells.size < 2 || cells.first().isBlank()) continue

        val licenseCell = cells.last()
        val licenseName = licenseCell.substringBefore(", ").trim()
        val licenseEvidence = licenseCell.substringAfter(", ", "").trim()
        val source = (cells.subList(1, cells.lastIndex) + licenseEvidence)
            .filter { it.isNotBlank() }
            .joinToString(" · ")

        val category = when {
            "contributor" in section.lowercase() -> LicenseCategory.CONTRIBUTORS
            "font" in section.lowercase() -> LicenseCategory.FONTS
            else -> LicenseCategory.LIBRARIES
        }

        notices += LicenseNotice(
            id = "notice_${notices.size}",
            name = cells.first(),
            source = source,
            licenseName = licenseName,
            section = section,
            category = category
        )
    }
    return notices
}

internal fun getItemIcon(item: LicenseNotice): DrawableResource {
    val name = item.name.lowercase()
    return when {
        item.category == LicenseCategory.CONTRIBUTORS -> Res.drawable.ic_rounded_person
        item.category == LicenseCategory.FONTS -> Res.drawable.ic_rounded_font_download
        name.contains("mpv") || name.contains("jaudiotagger") || name.contains("vorbis") ->
            Res.drawable.ic_rounded_graphic_eq
        name.contains("compose") || name.contains("material") || name.contains("skiko") ->
            Res.drawable.ic_rounded_palette
        name.contains("okhttp") ->
            Res.drawable.ic_rounded_public
        name.contains("sqlite") ->
            Res.drawable.ic_rounded_dataset
        name.contains("kuromoji") || name.contains("pinyin") || name.contains("icu") ->
            Res.drawable.ic_rounded_sort_by_alpha
        name.contains("jna") || name.contains("dbus") ->
            Res.drawable.ic_rounded_computer
        else ->
            Res.drawable.ic_rounded_code
    }
}

internal fun getLicenseText(item: LicenseNotice, fallbackOflText: String): String {
    val name = item.name.lowercase()
    val license = item.licenseName.lowercase()
    val path = when {
        "vulkan" in name -> "licenses/texts/VulkanRT-License.txt"
        item.category == LicenseCategory.CONTRIBUTORS && "mit" in license ->
            "licenses/PIXELPLAYER_CONTRIBUTORS.txt"
        "lgpl-3" in license -> "licenses/texts/LGPL-3.0.txt"
        "lgpl" in license -> "licenses/texts/LGPL-2.1.txt"
        "gpl" in license -> "licenses/texts/GPL-3.0.txt"
        "apache" in license -> "licenses/texts/Apache-2.0.txt"
        "mit" in license -> "licenses/texts/MIT.txt"
        "boost" in license -> "licenses/texts/BSL-1.0.txt"
        "bsd" in license -> "licenses/texts/BSD-3-Clause.txt"
        "icu" in license || "unicode" in license -> "licenses/texts/ICU.txt"
        "ofl" in license || "font" in license || item.category == LicenseCategory.FONTS ->
            "licenses/texts/OFL-1.1.txt"
        else -> null
    }
    val loaded = path?.let { readResourceText(it) }?.trim().orEmpty()
    return if (loaded.isNotBlank()) loaded else fallbackOflText.trim()
}

internal fun readResourceText(path: String): String {
    return runCatching {
        val stream = Thread.currentThread().contextClassLoader.getResourceAsStream(path)
        stream?.bufferedReader()?.use { it.readText() } ?: ""
    }.getOrDefault("")
}


internal sealed interface MarkdownBlock {
    data class Header1(val text: String) : MarkdownBlock
    data class Header2(val text: String) : MarkdownBlock
    data class Header3(val text: String) : MarkdownBlock
    data class SectionTitle(val text: String) : MarkdownBlock
    data class Paragraph(val text: String) : MarkdownBlock
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MarkdownBlock
    data object Divider : MarkdownBlock
}

internal fun parseMarkdownBlocks(markdown: String): List<MarkdownBlock> {
    val blocks = mutableListOf<MarkdownBlock>()
    val lines = markdown.lines()
    var i = 0

    while (i < lines.size) {
        val rawLine = lines[i]
        val line = rawLine.trim()

        when {
            line.isEmpty() -> {
                i++
            }
            line.startsWith("# ") -> {
                blocks += MarkdownBlock.Header1(line.removePrefix("# ").trim())
                i++
            }
            line.startsWith("## ") -> {
                blocks += MarkdownBlock.Header2(line.removePrefix("## ").trim())
                i++
            }
            line.startsWith("### ") -> {
                blocks += MarkdownBlock.Header3(line.removePrefix("### ").trim())
                i++
            }
            line == "---" -> {
                blocks += MarkdownBlock.Divider
                i++
            }
            line.startsWith("|") -> {
                val tableLines = mutableListOf<String>()
                while (i < lines.size && lines[i].trim().startsWith("|")) {
                    tableLines.add(lines[i].trim())
                    i++
                }
                if (tableLines.size >= 2) {
                    val headers = tableLines[0].trim('|').split('|').map { it.trim() }
                    val dataRows = tableLines.drop(2).mapNotNull { tableRow ->
                        val cells = tableRow.trim('|').split('|').map { it.trim() }
                        if (cells.isNotEmpty() && !cells.all { TableSeparatorRegex.matches(it) }) cells else null
                    }
                    blocks += MarkdownBlock.Table(headers, dataRows)
                }
            }
            line.endsWith(":") && line.length <= 80 -> {
                blocks += MarkdownBlock.SectionTitle(line)
                i++
            }
            else -> {
                blocks += MarkdownBlock.Paragraph(line)
                i++
            }
        }
    }
    return blocks
}

