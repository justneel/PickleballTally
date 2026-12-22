// SPDX-FileCopyrightText: 2025 Neel B Parekh
// SPDX-License-Identifier: GPL-3.0-or-later

package com.justneel.pickleballtally.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.justneel.pickleballtally.Navigator
import com.justneel.pickleballtally.proto.Input
import com.justneel.pickleballtally.proto.TallySettings
import com.justneel.pickleballtally.proto.copy
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class ControlsWithInputs {
    ResetGame,
    OpposingSideScore,
    LocalSideScore,
    Undo,
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @param:ApplicationContext val context: Context,
//    val navigator: Navigator,
    private val settingsStore: DataStore<TallySettings>
) : ViewModel() {

    val settingsFlow = settingsStore.data

    fun changeControl(controlsWithInputs: ControlsWithInputs, input: Input, registered: Boolean) {
        viewModelScope.launch {
            settingsStore.updateData { settings ->
                val builder = settings.toBuilder()

                val mutableLocalScore = builder.localScoreInputList.toMutableList()
                val mutableOpposingScore = builder.oppositeScoreInputList.toMutableList()
                val mutableResetGame = builder.resetGameInputList.toMutableList()
                val mutableUndo = builder.undoInputList.toMutableList()

                if (registered) {
                    mutableLocalScore.remove(input)
                    mutableOpposingScore.remove(input)
                    mutableResetGame.remove(input)
                    mutableUndo.remove(input)
                }
                when (controlsWithInputs) {
                    ControlsWithInputs.OpposingSideScore -> {
                        if (registered) {
                            mutableOpposingScore.add(input)
                        } else {
                            mutableOpposingScore.remove(input)
                        }
                    }

                    ControlsWithInputs.LocalSideScore -> {
                        if (registered) {
                            mutableLocalScore.add(input)
                        } else {
                            mutableLocalScore.remove(input)
                        }
                    }

                    ControlsWithInputs.ResetGame -> {
                        if (registered) {
                            mutableResetGame.add(input)
                        } else {
                            mutableResetGame.remove(input)
                        }
                    }

                    ControlsWithInputs.Undo -> {
                        if (registered) {
                            mutableUndo.add(input)
                        } else {
                            mutableUndo.remove(input)
                        }
                    }
                }

                builder.clearLocalScoreInput()
                builder.addAllLocalScoreInput(mutableLocalScore)

                builder.clearOppositeScoreInput()
                builder.addAllOppositeScoreInput(mutableOpposingScore)

                builder.clearResetGameInput()
                builder.addAllResetGameInput(mutableResetGame)

                builder.clearUndoInput()
                builder.addAllUndoInput(mutableUndo)

                return@updateData builder.build()
            }
        }
    }

    fun setShowTime(value: Boolean) {
        viewModelScope.launch {
            settingsStore.updateData {
                it.copy {
                    showTime = value
                }
            }
        }
    }

    fun setShowHeartRate(value: Boolean) {
        viewModelScope.launch {
            settingsStore.updateData {
                it.copy {
                    showHeartRate = value
                }
            }
        }
    }

    fun enableVibrations(value: Boolean) {
        viewModelScope.launch {
            settingsStore.updateData {
                it.copy {
                    vibrateOnInput = value
                }
            }
        }
    }

    fun setLogExercise(value: Boolean) {
        viewModelScope.launch {
            settingsStore.updateData {
                it.copy {
                    logExercise = value
                }
            }
        }
    }

    fun selectExercise() {

    }
}


 fun TallySettings.getInputs(controlsWithInputs: ControlsWithInputs): MutableList<Input> {
    return when (controlsWithInputs) {
        ControlsWithInputs.ResetGame -> resetGameInputList
        ControlsWithInputs.OpposingSideScore -> oppositeScoreInputList
        ControlsWithInputs.LocalSideScore -> localScoreInputList
        ControlsWithInputs.Undo -> undoInputList
    }
}

fun TallySettings.getInputValueList(controlsWithInputs: ControlsWithInputs): MutableList<Int> {
    return when (controlsWithInputs) {
        ControlsWithInputs.ResetGame -> resetGameInputValueList
        ControlsWithInputs.OpposingSideScore -> oppositeScoreInputValueList
        ControlsWithInputs.LocalSideScore -> localScoreInputValueList
        ControlsWithInputs.Undo -> undoInputValueList
    }
}

fun TallySettings.isSelected(controlsWithInputs: ControlsWithInputs, input: Input): Boolean {
    return getInputs(controlsWithInputs).contains(input)
}

fun TallySettings.getControlsForInput(input: Input) : List<ControlsWithInputs> {
    return buildList {
        if (resetGameInputList.contains(input)) {
            add(ControlsWithInputs.ResetGame)
        }
        if (undoInputList.contains(input)) {
            add(ControlsWithInputs.Undo)
        }
        if (localScoreInputList.contains(input)) {
            add(ControlsWithInputs.LocalSideScore)
        }
        if (oppositeScoreInputList.contains(input)) {
            add(ControlsWithInputs.OpposingSideScore)
        }
    }
}
