package com.justneel.pickleballtally

import android.app.Activity
import android.content.Intent
import android.util.Log
import com.justneel.pickleballtally.chooseserver.ChooseServerActivity
import com.justneel.pickleballtally.newgame.NewGameActivity
import com.justneel.pickleballtally.scorekeeper.ScoreKeeperActivity
import com.justneel.pickleballtally.scorekeeper.Side
import com.justneel.pickleballtally.service.stopTrackingExercise
import com.justneel.pickleballtally.settings.ControlsWithInputs
import com.justneel.pickleballtally.settings.SettingsActivity
import com.justneel.pickleballtally.settings.changecontrols.ChangeControlsActivity
import com.justneel.pickleballtally.settings.changecontrols.input.ChooseInputsActivity

class Navigator constructor(private val context: Activity) {

    fun launchScoreKeeper(serving: Side) {
        Log.d(TAG, "launchScoreKeeper: $serving")
        context.startActivity(
            Intent(context, ScoreKeeperActivity::class.java)
                .putExtra(
                    ScoreKeeperActivity.INTENT_KEY_STARTING_SERVER,
                    serving.ordinal
                )
        )
    }

    fun launchSettings() {
        Log.d(TAG, "launchSettings")
        context.startActivity(
            Intent(context, SettingsActivity::class.java)
        )
    }

    fun launchChangeControls() {
        Log.d(TAG, "launchChangeControls")
        context.startActivity(
            Intent(context, ChangeControlsActivity::class.java)
        )
    }

    fun launchChooseInputs(controlsWithInputs: ControlsWithInputs) {
        Log.d(TAG, "launchChooseInputs: $controlsWithInputs")
        context.startActivity(
            Intent(context, ChooseInputsActivity::class.java)
                .putExtra(
                    ChooseInputsActivity.EXTRA_CONTROL,
                    controlsWithInputs.name
                )
        )
    }

    fun launchConfirmNewGame() {
        Log.d(TAG, "launchConfirmNewGame")
        context.startActivity(
            Intent(context, NewGameActivity::class.java)
        )
    }

    fun newGame() {
        Log.d(TAG, "new Game")
        context.startActivity(
            Intent(
                context,
                ChooseServerActivity::class.java
            )
        )
        context.finish()
    }

    fun endSession() {
        Log.d(TAG, "endSession")
        stopTrackingExercise(context)
        context.finishAffinity()

    }

    companion object {
        private val TAG = "Navigator"
    }
}
