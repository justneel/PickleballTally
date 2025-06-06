package com.justneel.pickleballtally.scorekeeper

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.justneel.pickleballtally.Navigator
import com.justneel.pickleballtally.proto.Input
import com.justneel.pickleballtally.proto.TallySettings
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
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
    val showResetConfirmation: Boolean = false,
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
//    private val navigator: Navigator,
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

    var lastScoreChangeTimeMs = 0L
    var lastUndoTimeMs = 0L

    fun onResetConfirmation(confirmed: Boolean) {
        if (confirmed) {
//            navigator.newGame()
        } else {
            uiStateFlow.update {
                it.copy(
                    showResetConfirmation = false
                )
            }
        }
    }

    fun processInput(input: Input) {
        Log.d("TAG", "processInput: $input")
        viewModelScope.launch {
            val settings = settings.first()
            if (settings.resetGameInputList.contains(input)) {
                scoreKeeperVibrations.vibrate(VibrationEvent.MaybeNewGame)
                uiStateFlow.update {
                    it.copy(showResetConfirmation = true)
                }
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
        lastScoreChangeTimeMs = System.currentTimeMillis()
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
        if (lastUndoTimeMs + UNDO_DEBOUNCE_TIME > System.currentTimeMillis()) {
            Log.d(TAG, "Debounce undo")
            return
        }
        lastUndoTimeMs = System.currentTimeMillis()
        uiStateFlow.update { state ->
            return@update if (state.showResetConfirmation) {
                state.copy(showResetConfirmation = false)
            } else if (state.history.isEmpty()) {
                state
            } else {
                scoreKeeperVibrations.vibrate(VibrationEvent.Undo)
                state.history.last()
            }
        }
    }

    private fun processScore(sideThatWon: Side) {
        if ((lastScoreChangeTimeMs + SCORE_DEBOUNCE_TIME) > System.currentTimeMillis()) {
            ignoredInputCountFlow.update { it + 1 }
            return
        }
        uiStateFlow.update { state ->
            lastScoreChangeTimeMs = System.currentTimeMillis()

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

    fun setDimMode(dimMode: Boolean) {
        uiStateFlow.update { it.copy(dimMode = dimMode) }
    }

    companion object {
        private val TAG = "TallyViewModel"
        private val SCORE_DEBOUNCE_TIME = 5000
        private val UNDO_DEBOUNCE_TIME = 500
//        private val TIME_BETWEEN_ACTIONS = 10000
    }
}