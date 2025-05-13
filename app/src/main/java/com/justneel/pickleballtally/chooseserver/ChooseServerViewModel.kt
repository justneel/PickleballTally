package com.justneel.pickleballtally.chooseserver

import androidx.lifecycle.ViewModel
import com.justneel.pickleballtally.Navigator
import com.justneel.pickleballtally.scorekeeper.ScoreKeeperState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class ChooseServerViewModel @Inject constructor(val navigator: Navigator) : ViewModel() {

    fun chooseServingSide(side: ScoreKeeperState.Side) {
        navigator.launchScoreKeeper(serving = side)
    }

    fun openSettings() {
        navigator.launchSettings()
    }
}