// SPDX-FileCopyrightText: 2025 Neel B Parekh
// SPDX-License-Identifier: GPL-3.0-or-later

package com.justneel.pickleballtally.scorekeeper

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.justneel.pickleballtally.HEART_RATE_PERMISSION
import com.justneel.pickleballtally.chooseserver.ChooseServerActivity
import com.justneel.pickleballtally.proto.Input
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowSystemClock
import java.time.Duration

@RunWith(AndroidJUnit4::class)
class ScoreKeeperActivityTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val notificationManager = app.getSystemService(NotificationManager::class.java)

    private fun gameIntent() = Intent(app, ScoreKeeperActivity::class.java)
        .putExtra(ScoreKeeperActivity.INTENT_KEY_STARTING_SERVER, Side.LOCAL.ordinal)

    private fun launchGame(): ActivityScenario<ScoreKeeperActivity> =
        ActivityScenario.launch<ScoreKeeperActivity>(gameIntent())
            .also { ShadowSystemClock.advanceBy(Duration.ofSeconds(6)) }

    private fun ActivityScenario<ScoreKeeperActivity>.scorePoint() =
        onActivity { it.scoreKeeperViewModel.processInput(Input.SINGLE_TAP_BOTTOM) }

    private fun allowNotifications() =
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

    @Test
    fun `tapping the bottom half scores for your side`() {
        launchGame().use {
            compose.onNodeWithText("0 - 0 - 2").assertIsDisplayed()

            compose.onRoot().performTouchInput { click(bottomCenter.copy(y = height * 0.85f)) }
            // A single tap waits to see whether it becomes a double tap.
            compose.mainClock.advanceTimeBy(1_000)

            compose.onNodeWithText("1 - 0 - 2").assertIsDisplayed()
        }
    }

    @Test
    fun `score survives when the system recreates the activity`() {
        launchGame().use {
            it.scorePoint()
            it.recreate()
            compose.onNodeWithText("1 - 0 - 2").assertIsDisplayed()
        }
    }

    @Test
    fun `an intent without a server keeps the current game`() {
        launchGame().use { scenario ->
            scenario.scorePoint()
            scenario.onActivity {
                InstrumentationRegistry.getInstrumentation()
                    .callActivityOnNewIntent(it, Intent(it, ScoreKeeperActivity::class.java))
            }
            compose.onNodeWithText("1 - 0 - 2").assertIsDisplayed()
        }
    }

    @Test
    fun `without a game it opens the server choice instead of crashing`() {
        val intent = Intent(app, ScoreKeeperActivity::class.java)
        ActivityScenario.launch<ScoreKeeperActivity>(intent).use {
            assertEquals(
                ChooseServerActivity::class.java.name,
                shadowOf(app).nextStartedActivity.component?.className
            )
        }
    }

    @Test
    fun `it requests heart rate and notification permissions`() {
        launchGame().use { scenario ->
            scenario.onActivity {
                assertEquals(
                    listOf(HEART_RATE_PERMISSION, Manifest.permission.POST_NOTIFICATIONS),
                    shadowOf(it).lastRequestedPermission?.requestedPermissions?.toList()
                )
            }
        }
    }

    @Test
    fun `ongoing notification returns to the game and is removed when the game ends`() {
        allowNotifications()
        launchGame().use { scenario ->
            val notification = notificationManager.activeNotifications.single().notification
            assertNotNull(notificationManager.getNotificationChannel(notification.channelId))

            val intent = shadowOf(notification.contentIntent).savedIntent
            assertEquals(ScoreKeeperActivity::class.java.name, intent.component?.className)
            val expectedFlags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            assertEquals(expectedFlags, intent.flags and expectedFlags)

            scenario.onActivity { it.finish() }
        }
        assertTrue(notificationManager.activeNotifications.isEmpty())
    }
}
