// SPDX-FileCopyrightText: 2025 Neel B Parekh
// SPDX-License-Identifier: GPL-3.0-or-later

package com.justneel.pickleballtally.scorekeeper

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.justneel.pickleballtally.DEFAULT_SETTINGS
import com.justneel.pickleballtally.FakeSettingsStore
import com.justneel.pickleballtally.proto.Input
import com.justneel.pickleballtally.service.TrackExerciseConnection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class ScoreKeeperViewModelTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val store = FakeSettingsStore()
    private val viewModel =
        ScoreKeeperViewModel(context, store, TrackExerciseConnection.create(context))
    private val state get() = viewModel.uiState.value

    /** The score as players call it: serving side, receiving side, server number. */
    private val score get() = "${state.servingPoints}-${state.receivingPoints}-${state.serverCount}"

    @Before
    fun startGame() {
        viewModel.startNewGame(Side.LOCAL)
        waitForLockout()
    }

    private fun advance(ms: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))

    /** Waits until the app accepts scores again, and until any window after an undo closes. */
    private fun waitForLockout() = advance(10_000)

    private fun rally(winner: Side) {
        viewModel.processInput(if (winner == Side.LOCAL) Input.SINGLE_TAP_BOTTOM else Input.SINGLE_TAP_TOP)
        waitForLockout()
    }

    private fun undo() {
        viewModel.processInput(Input.SWIPE_FROM_LEFT)
        advance(600)
    }

    @Test
    fun `game starts at 0-0-2 with the server on the right`() {
        assertEquals("0-0-2", score)
        assertEquals(Side.LOCAL, state.servingSide)
        assertEquals(PlayerPosition.Right, state.serverPosition)
        assertEquals(Action.Start, state.lastAction)
    }

    @Test
    fun `serving side scores and the same server switches position`() {
        rally(Side.LOCAL)
        assertEquals("1-0-2", score)
        assertEquals(PlayerPosition.Left, state.serverPosition)
        assertEquals(Action.SameServer, state.lastAction)

        rally(Side.LOCAL)
        assertEquals("2-0-2", score)
        assertEquals(PlayerPosition.Right, state.serverPosition)
    }

    @Test
    fun `first service loss of the game is a side out`() {
        rally(Side.OPPOSING)

        assertEquals("0-0-1", score)
        assertEquals(Side.OPPOSING, state.servingSide)
        assertEquals(PlayerPosition.Right, state.serverPosition)
        assertEquals(Action.SideOut, state.lastAction)
    }

    @Test
    fun `later service losses go to the second server and then side out`() {
        rally(Side.OPPOSING)

        rally(Side.LOCAL)
        assertEquals("0-0-2", score)
        assertEquals(Side.OPPOSING, state.servingSide)
        assertEquals(PlayerPosition.Left, state.serverPosition)
        assertEquals(Action.ChangeServer, state.lastAction)

        rally(Side.LOCAL)
        assertEquals("0-0-1", score)
        assertEquals(Side.LOCAL, state.servingSide)
        assertEquals(PlayerPosition.Right, state.serverPosition)
    }

    @Test
    fun `score is called from the serving side`() {
        rally(Side.LOCAL)
        rally(Side.LOCAL)
        rally(Side.OPPOSING)
        assertEquals("0-2-1", score)

        rally(Side.OPPOSING)
        assertEquals("1-2-1", score)
        assertEquals(2, state.localScore)
        assertEquals(1, state.opposingScore)
    }

    @Test
    fun `undo steps back through the whole game and stops at the start`() {
        val states = mutableListOf(state)
        listOf(Side.LOCAL, Side.OPPOSING, Side.LOCAL, Side.LOCAL, Side.LOCAL).forEach {
            rally(it)
            states += state
        }

        for (expected in states.dropLast(1).reversed()) {
            undo()
            assertEquals(expected, state)
        }
        undo()
        assertEquals("0-0-2", score)
    }

    @Test
    fun `undo doesn't bring back a dimmed screen`() {
        viewModel.setDimMode(true)
        rally(Side.LOCAL)
        viewModel.setDimMode(false)

        undo()

        assertEquals(false, state.dimMode)
    }

    @Test
    fun `scores within five seconds of the last one are ignored and counted`() {
        viewModel.processInput(Input.SINGLE_TAP_BOTTOM)
        advance(4_900)
        viewModel.processInput(Input.SINGLE_TAP_BOTTOM)
        assertEquals("1-0-2", score)
        assertEquals(1, viewModel.ignoredInputCount.value)

        advance(600)
        viewModel.processInput(Input.SINGLE_TAP_BOTTOM)
        assertEquals("2-0-2", score)
    }

    @Test
    fun `scores are accepted without a wait after an undo`() {
        rally(Side.LOCAL)
        rally(Side.LOCAL)
        undo()

        viewModel.processInput(Input.SINGLE_TAP_TOP)
        advance(600)
        viewModel.processInput(Input.SINGLE_TAP_TOP)

        assertEquals("1-1-1", score)
    }

    @Test
    fun `the lockout returns once the window after an undo closes`() {
        rally(Side.LOCAL)
        undo()
        advance(9_000)

        viewModel.processInput(Input.SINGLE_TAP_BOTTOM)
        advance(600)
        viewModel.processInput(Input.SINGLE_TAP_BOTTOM)

        assertEquals("1-0-2", score)
    }

    @Test
    fun `a second gesture within half a second is dropped`() {
        rally(Side.LOCAL)
        rally(Side.LOCAL)

        viewModel.processInput(Input.SWIPE_FROM_LEFT)
        advance(400)
        viewModel.processInput(Input.SWIPE_FROM_LEFT)

        assertEquals("1-0-2", score)
    }

    @Test
    fun `gestures follow the settings`() {
        store.data.value = DEFAULT_SETTINGS.toBuilder()
            .clearLocalScoreInput().addLocalScoreInput(Input.DOUBLE_TAP_TOP)
            .build()

        viewModel.processInput(Input.SINGLE_TAP_BOTTOM)
        waitForLockout()
        assertEquals("0-0-2", score)

        viewModel.processInput(Input.DOUBLE_TAP_TOP)
        assertEquals("1-0-2", score)
    }

    @Test
    fun `a new game clears the score and its history`() {
        rally(Side.LOCAL)

        viewModel.startNewGame(Side.OPPOSING)

        assertEquals("0-0-2", score)
        assertEquals(Side.OPPOSING, state.servingSide)
        assertTrue(state.history.isEmpty())
    }
}
