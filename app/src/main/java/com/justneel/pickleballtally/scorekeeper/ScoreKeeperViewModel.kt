// SPDX-FileCopyrightText: 2025 Neel B Parekh
// SPDX-License-Identifier: GPL-3.0-or-later

package com.justneel.pickleballtally.scorekeeper

import android.content.Context
import android.os.SystemClock
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.justneel.pickleballtally.Navigator
import com.justneel.pickleballtally.proto.Input
import com.justneel.pickleballtally.proto.TallySettings
import com.justneel.pickleballtally.service.TrackExerciseConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ScoreKeeperState(
    val servingSide: Side = Side.UNKNOWN,
    val serverPosition: PlayerPosition = PlayerPosition.Right,
    val serverCount: Int = 2,
    val opposingScore: Int = 0,
    val localScore: Int = 0,
    val history: List<ScoreKeeperState> = emptyList(),
    val dimMode: Boolean = false,
    val lastAction: Action = Action.Start,
) {
    val count: Int = history.size
    val servingPoints = when (servingSide) {
        Side.OPPOSING -> opposingScore
        Side.LOCAL -> localScore
        Side.UNKNOWN -> 0
    }
    val receivingPoints = when (servingSide) {
        Side.OPPOSING -> localScore
        Side.LOCAL -> opposingScore
        Side.UNKNOWN -> 0
    }

    init {
        assert(
            serverCount == 1 || serverCount == 2,
            { "Server count must be 1 or 2.  $serverCount is invalid" })
        assert(opposingScore >= 0)
        assert(localScore >= 0)
    }
}

enum class Side {
    UNKNOWN,
    OPPOSING,
    LOCAL,
    ;

    fun flip(): Side = when (this) {
        OPPOSING -> LOCAL
        LOCAL -> OPPOSING
        UNKNOWN -> throw IllegalStateException()
    }
}

enum class PlayerPosition {
    Right,
    Left,
    ;

    fun flip(): PlayerPosition = when (this) {
        Right -> Left
        Left -> Right
    }
}

enum class Action {
    Start,
    SameServer,
    ChangeServer,
    SideOut,
}

@HiltViewModel
class ScoreKeeperViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val settingsStore: DataStore<TallySettings>,
    val serviceConnection: TrackExerciseConnection,
) : ViewModel() {

    val settings = settingsStore.data

    private val scoreKeeperVibrations = ScoreKeeperVibrations(
        context = context,
        settingsStore = settingsStore,
        scope = viewModelScope
    )

    private val uiStateFlow = MutableStateFlow(ScoreKeeperState())
    val uiState: StateFlow<ScoreKeeperState> = uiStateFlow.asStateFlow()

    private val ignoredInputCountFlow = MutableStateFlow(0)
    val ignoredInputCount: StateFlow<Int> = ignoredInputCountFlow.asStateFlow()

    private val redosAllowed = MutableStateFlow(false)

    // Measured with elapsedRealtime(), because a time sync can move the wall clock backward.
    var lastScoreChangeTimeMs = 0L
    var lastInputTime = 0L

    var navigator: Navigator? = null

    fun processInput(input: Input) {
        if (lastInputTime + DEBOUNCE_TIME > SystemClock.elapsedRealtime()) {
            Log.d(TAG, "Debouncing input")
            return
        }
        lastInputTime = SystemClock.elapsedRealtime()
        Log.d(TAG, "processInput: $input")
        viewModelScope.launch {
            val settings = settings.first()
            if (settings.resetGameInputList.contains(input)) {
                scoreKeeperVibrations.vibrate(VibrationEvent.MaybeNewGame)
                navigator?.launchConfirmNewGame() ?: Log.e(TAG, "Navigator was null in processInput")
            } else if (settings.oppositeScoreInputList.contains(input)) {
                onOpposingScore()
            } else if (settings.localScoreInputList.contains(input)) {
                onLocalScore()
            } else if (settings.undoInputList.contains(input)) {
                undo()
            } else {
                Log.d(TAG, "No setting contained: $input")
            }
        }
    }

    fun startNewGame(servingSide: Side) {
        Log.d(TAG, "starting new game with server: $servingSide")
        lastScoreChangeTimeMs = SystemClock.elapsedRealtime()
        scoreKeeperVibrations.vibrate(VibrationEvent.NewGame)
        uiStateFlow.update {
            ScoreKeeperState(servingSide = servingSide)
        }
    }

    private fun onOpposingScore() {
        Log.d(TAG, "opposingScore()")
        processScore(Side.OPPOSING)
    }

    private fun onLocalScore() {
        Log.d(TAG, "localScore()")
        processScore(Side.LOCAL)
    }

    private fun undo() {
        Log.d(TAG, "undo()")
        lastScoreChangeTimeMs = 0
        ignoredInputCountFlow.update { 0 }
        temporarilyAllowRedos()
        uiStateFlow.update { state ->
            return@update if (state.history.isEmpty()) {
                state
            } else {
                scoreKeeperVibrations.vibrate(VibrationEvent.Undo)
                // Restore the score, but not whether the screen was dimmed at the time.
                state.history.last().copy(dimMode = state.dimMode)
            }
        }
    }

    private fun processScore(sideThatWon: Side) {
        if (redosAllowed.value) {
            Log.d(TAG, "In redo allowed time")
            temporarilyAllowRedos()
        } else if ((lastScoreChangeTimeMs + INPUT_IGNORE_TIME) > SystemClock.elapsedRealtime()) {
            ignoredInputCountFlow.update { it + 1 }
            return
        }
        uiStateFlow.update { state ->
            lastScoreChangeTimeMs = SystemClock.elapsedRealtime()

            if (state.servingSide == Side.UNKNOWN) {
                throw IllegalArgumentException("process score while server was ${state.servingSide}")
            }
            if (state.servingSide == sideThatWon) {
                if (state.servingSide == Side.LOCAL) {
                    Log.d(TAG, "+1 for the locals")
                    scoreKeeperVibrations.vibrate(VibrationEvent.LocalScore)
                    return@update state.copy(
                        localScore = state.localScore + 1,
                        serverPosition = state.serverPosition.flip(),
                        lastAction = Action.SameServer,
                        history = state.history.plus(state)
                    )
                } else if (state.servingSide == Side.OPPOSING) {
                    Log.d(TAG, "+1 for opposing")
                    scoreKeeperVibrations.vibrate(VibrationEvent.OpposingScore)
                    return@update state.copy(
                        opposingScore = state.opposingScore + 1,
                        serverPosition = state.serverPosition.flip(),
                        lastAction = Action.SameServer,
                        history = state.history.plus(state)
                    )
                } else {
                    throw IllegalStateException()
                }
            }

            var newServer = state.servingSide
            var newServerCount = state.serverCount + 1
            var newServerPositon: PlayerPosition
            var action : Action
            if (newServerCount > 2) {
                Log.d(TAG, "sideOut")
                scoreKeeperVibrations.vibrate(VibrationEvent.OpposingScore_SideOut)
                newServerCount = 1
                action = Action.SideOut
                newServer = newServer.flip()
                newServerPositon = PlayerPosition.Right
            } else {
                Log.d(TAG, "Change server")
                scoreKeeperVibrations.vibrate(VibrationEvent.OpposingScore_ChangeServer)
                newServerPositon = state.serverPosition.flip()
                action = Action.ChangeServer
            }

            return@update state.copy(
                servingSide = newServer,
                serverCount = newServerCount,
                serverPosition = newServerPositon,
                lastAction = action,
                history = state.history.plus(state)
            )
        }
    }

    var redoJob : Job? = null
    private fun temporarilyAllowRedos() {
        redoJob?.cancel()
        redosAllowed.update { true }
        redoJob = viewModelScope.launch {
            delay(POST_UNDO_ALLOW_INPUT_TIME)
            redosAllowed.update { false }
            redoJob = null
            Log.d(TAG, "End of redos allowed time")
        }
    }

    fun setDimMode(dimMode: Boolean) {
        uiStateFlow.update { it.copy(dimMode = dimMode) }
    }

    companion object {
        private val TAG = "TallyViewModel"
        val INPUT_IGNORE_TIME = 5000
        val DEBOUNCE_TIME = 500

        val POST_UNDO_ALLOW_INPUT_TIME : Long = 8000
    }
}