// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.data.model

import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.StringResource

enum class StatsTimeRange(val displayNameRes: StringResource) {
    DAY(Res.string.stats_range_day),
    WEEK(Res.string.stats_range_week),
    MONTH(Res.string.stats_range_month),
    YEAR(Res.string.stats_range_year),
    ALL(Res.string.stats_range_all);

    fun resolveBounds(
            nowMillis: Long = System.currentTimeMillis(),
            zoneId: ZoneId = ZoneId.systemDefault()
    ): Pair<Long?, Long> {
        val safeNow = nowMillis.coerceAtLeast(0L)
        val zonedNow = Instant.ofEpochMilli(safeNow).atZone(zoneId)

        return when (this) {
            DAY -> {
                val start = zonedNow.toLocalDate().atStartOfDay(zoneId).toInstant().toEpochMilli()
                start to safeNow
            }
            WEEK -> {
                val startOfWeek =
                        zonedNow.toLocalDate()
                                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val start = startOfWeek.atStartOfDay(zoneId).toInstant().toEpochMilli()
                start to safeNow
            }
            MONTH -> {
                val startOfMonth = zonedNow.toLocalDate().withDayOfMonth(1)
                val start = startOfMonth.atStartOfDay(zoneId).toInstant().toEpochMilli()
                start to safeNow
            }
            YEAR -> {
                val startOfYear = zonedNow.toLocalDate().withDayOfYear(1)
                val start = startOfYear.atStartOfDay(zoneId).toInstant().toEpochMilli()
                start to safeNow
            }
            ALL -> {
                null to safeNow
            }
        }
    }
}
