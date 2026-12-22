// SPDX-FileCopyrightText: 2025 Neel B Parekh
// SPDX-License-Identifier: GPL-3.0-or-later

package com.justneel.pickleballtally.chooseserver

import android.app.Activity
import android.app.Application
import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.justneel.pickleballtally.Navigator
import com.justneel.pickleballtally.OngoingNotificationManager
import com.justneel.pickleballtally.proto.TallySettings
import com.justneel.pickleballtally.scorekeeper.ScoreKeeperState
import com.justneel.pickleballtally.scorekeeper.Side
import com.justneel.pickleballtally.service.TrackExerciseConnection
import com.justneel.pickleballtally.service.stopTrackingExercise
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ActivityContext
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.system.exitProcess

data class ChooseServerState(
    val showConfirmEndGameDialog : Boolean = false,
    val exerciseTrackingStarted: Boolean = false,
)

@HiltViewModel
class ChooseServerViewModel @Inject constructor(
    @param:ApplicationContext val context: Context,
    settingsStore: DataStore<TallySettings>,
    val serviceConnection: TrackExerciseConnection,

    ) : ViewModel() {
    private val uiStateFlow = MutableStateFlow(ChooseServerState())
    val uiState: StateFlow<ChooseServerState> = uiStateFlow.asStateFlow()

    init {
        viewModelScope.launch {
            serviceConnection.serviceFlow.collect { service ->
                Log.d(TAG, "Got service: $service")
                    viewModelScope.launch {
                        service?.exerciseStartedState?.collect { newState ->
                            Log.d(TAG, "updated exercise tracking state: $newState")
                            uiStateFlow.update { it.copy(exerciseTrackingStarted = newState) }
                        }
                    }
//                uiStateFlow.update { it.copy(exerciseTrackingStarted = service?.exerciseStarted == true) }
            }
        }

    }
    val settings = settingsStore.data

//    fun chooseServingSide(side: Side) {
//        navigator.launchScoreKeeper(serving = side)
//    }
//
//    fun openSettings() {
//        navigator.launchSettings()
//    }

    fun maybeEndTrackedExercise() {
        uiStateFlow.update {
            it.copy(showConfirmEndGameDialog = true)
        }
    }

    fun cancelEndTrackedExercise() {
        uiStateFlow.update {
            it.copy(showConfirmEndGameDialog = false)
        }
    }

//    fun endTrackedExercise() {
//        stopTrackingExercise(context)
//        navigator.endSession()
//        // TODO: finish the activity
//    }

    companion object {
        private const val TAG = "ChooseServerViewModel"
    }
}