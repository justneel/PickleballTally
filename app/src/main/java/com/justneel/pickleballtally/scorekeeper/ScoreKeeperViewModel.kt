package com.justneel.pickleballtally.scorekeeper

import android.content.Context
import android.os.CombinedVibration
import android.os.VibrationEffect
import android.os.VibratorManager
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
) {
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

    init {
        assert(
            serverCount == 1 || serverCount == 2,
            { "Server count must be 1 or 2.  $serverCount is invalid" })
        assert(opposingScore >= 0)
        assert(localScore >= 0)
    }
}

@HiltViewModel
class ScoreKeeperViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val settingsStore: DataStore<TallySettings>,
    private val navigator: Navigator,
) :
    ViewModel() {
    val settings = settingsStore.data
    val vibrator = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager

    private val uiStateFlow = MutableStateFlow(ScoreKeeperState())
    val uiState: StateFlow<ScoreKeeperState> = uiStateFlow.asStateFlow()

    fun onResetConfirmation(confirmed: Boolean) {
        if (confirmed) {
            navigator.newGame()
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

    fun startNewGame(servingSide: ScoreKeeperState.Side) {
        Log.d(TAG, "starting new game with server: $servingSide")
        viewModelScope.launch {
            if (settings.first().vibrateOnInput) {
                vibrator.vibrate(
                    CombinedVibration.createParallel(
                        VibrationEffect.createPredefined(
                            VibrationEffect.EFFECT_DOUBLE_CLICK
                        )
                    )
                )
            }
        }
        uiStateFlow.update {
            ScoreKeeperState(servingSide = servingSide)
        }
    }

    private fun onOpposingScore() {
        Log.d(TAG, "opposingScore()")
        viewModelScope.launch {
            if (settings.first().vibrateOnInput) {
                vibrator.vibrate(
                    CombinedVibration.createParallel(
                        VibrationEffect.createPredefined(
                            VibrationEffect.EFFECT_TICK
                        )
                    )
                )
            }
        }

        processScore(ScoreKeeperState.Side.OPPOSING)
    }

    private fun onLocalScore() {
        Log.d(TAG, "localScore()")
        viewModelScope.launch {
            if (settings.first().vibrateOnInput) {
                vibrator.vibrate(
                    CombinedVibration.createParallel(
                        VibrationEffect.createPredefined(
                            VibrationEffect.EFFECT_TICK
                        )
                    )
                )
            }
        }
        processScore(ScoreKeeperState.Side.LOCAL)
    }

    private fun undo() {
        Log.d(TAG, "undo()")
        viewModelScope.launch {
            if (settings.first().vibrateOnInput) {
                vibrator.vibrate(
                    CombinedVibration.createParallel(
                        VibrationEffect.createPredefined(
                            VibrationEffect.EFFECT_HEAVY_CLICK
                        )
                    )
                )
            }
        }

        uiStateFlow.update { state ->
            return@update if (state.history.isEmpty()) {
                state
            } else {
                state.history.last()
            }
        }
    }

    private fun processScore(sideThatWon: ScoreKeeperState.Side) {
        uiStateFlow.update { state ->
            if (state.servingSide == ScoreKeeperState.Side.UNKNOWN) {
                throw IllegalArgumentException("process score while server was ${state.servingSide}")
            }
            if (state.servingSide == sideThatWon) {
                if (state.servingSide == ScoreKeeperState.Side.LOCAL) {
                    Log.d(TAG, "+1 for the locals")
                    return@update state.copy(
                        localScore = state.localScore + 1,
                        serverPosition = state.serverPosition.flip(),
                        history = state.history.plus(state)
                    )
                } else if (state.servingSide == ScoreKeeperState.Side.OPPOSING) {
                    Log.d(TAG, "+1 for opposing")
                    return@update state.copy(
                        opposingScore = state.opposingScore + 1,
                        serverPosition = state.serverPosition.flip(),
                        history = state.history.plus(state)
                    )
                } else {
                    throw IllegalStateException()
                }
            }

            var newServer = state.servingSide
            var newServerCount = state.serverCount + 1
            var newServerPositon: ScoreKeeperState.PlayerPosition
            if (newServerCount > 2) {
                newServerCount = 1
                Log.d(TAG, "sideOut")
                newServer = newServer.flip()
                newServerPositon = ScoreKeeperState.PlayerPosition.Right
            } else {
                Log.d(TAG, "Change server");
                newServerPositon = state.serverPosition.flip()
            }

            return@update state.copy(
                servingSide = newServer,
                serverCount = newServerCount,
                serverPosition = newServerPositon,
                history = state.history.plus(state)
            )
        }
    }

    companion object {
        private val TAG = "TallyViewModel";
    }
}