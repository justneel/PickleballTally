package com.justneel.pickleballtally.chooseserver

import androidx.datastore.core.DataStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.justneel.pickleballtally.Navigator
import com.justneel.pickleballtally.proto.TallySettings
import com.justneel.pickleballtally.scorekeeper.Side
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ChooseServerViewModel @Inject constructor(
    val navigator: Navigator,
    settingsStore: DataStore<TallySettings>,
) : ViewModel() {
    val settings = settingsStore.data

    init {
        viewModelScope.launch {
            settings.collect { settings ->
                // TODO
//                dfgfdg
            }
        }

    }

    fun chooseServingSide(side: Side) {
        navigator.launchScoreKeeper(serving = side)
    }

    fun openSettings() {
        navigator.launchSettings()
    }

    fun endTrackedExercise() {

    }
}