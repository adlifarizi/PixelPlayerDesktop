// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.lifecycle

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

import java.io.File
import java.lang.reflect.Proxy
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

import com.kayoi.pixelplayerdesktop.data.database.PixelPlayerDatabase
import com.kayoi.pixelplayerdesktop.domain.repository.MusicRepository
import com.kayoi.pixelplayerdesktop.presentation.viewmodel.StatsStateHolder

class AppShutdownCoordinatorTest {
    @Test
    fun statisticsStopBeforeDatabaseClosesWithoutCancellingOtherTasks() {
        val dbFile = File.createTempFile("test_shutdown", ".db")
        dbFile.deleteOnExit()
        val database = PixelPlayerDatabase(dbFile)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val started = CountDownLatch(1)
        val cleanupCompleted = AtomicBoolean(false)
        val repository = Proxy.newProxyInstance(
            MusicRepository::class.java.classLoader,
            arrayOf(MusicRepository::class.java)
        ) { _, method, _ ->
            when (method.name) {
                "getPlaybackEventsFlow" -> flow<Any> {
                    try {
                        started.countDown()
                        awaitCancellation()
                    } finally {
                        database.withConnection(readOnly = true) { conn ->
                            conn.createStatement().use { stmt ->
                                stmt.executeQuery("SELECT 42").use { result ->
                                    assertTrue(result.next())
                                    assertEquals(42, result.getInt(1))
                                }
                            }
                        }
                        cleanupCompleted.set(true)
                    }
                }
                else -> error("Unexpected repository call: ${method.name}")
            }
        } as MusicRepository
        val statsStateHolder = StatsStateHolder(repository, scope)

        startKoin {
            modules(module {
                single { statsStateHolder }
                single { database }
            })
        }
        AppShutdownCoordinator.resetForTesting()
        try {
            assertTrue(started.await(5, TimeUnit.SECONDS))
            AppShutdownCoordinator.performTeardown(timeoutMs = 5000L)

            assertTrue(scope.isActive)
            assertTrue(cleanupCompleted.get())
            assertFailsWith<IllegalStateException> { database.getConnection(readOnly = true) }
        } finally {
            AppShutdownCoordinator.resetForTesting()
            stopKoin()
            scope.cancel()
            database.close()
        }
    }
}
