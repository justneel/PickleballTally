package com.justneel.pickleballtally

import android.app.Activity
import android.content.Intent
import com.justneel.pickleballtally.chooseserver.ChooseServerActivity
import com.justneel.pickleballtally.scorekeeper.ScoreKeeperActivity
import com.justneel.pickleballtally.scorekeeper.Side
import com.justneel.pickleballtally.service.stopTrackingExercise
import com.justneel.pickleballtally.settings.ControlsWithInputs
import com.justneel.pickleballtally.settings.SettingsActivity
import com.justneel.pickleballtally.settings.changecontrols.ChangeControlsActivity
import com.justneel.pickleballtally.settings.changecontrols.input.ChooseInputsActivity

class Navigator constructor(private val context: Activity) {

    fun launchScoreKeeper(serving: Side) {
        context.startActivity(
            Intent(context, ScoreKeeperActivity::class.java)
                .putExtra(
                    ScoreKeeperActivity.INTENT_KEY_STARTING_SERVER,
                    serving.ordinal
                )
        )
    }

    fun launchSettings() {
        context.startActivity(
            Intent(context, SettingsActivity::class.java)
        )
    }

    fun launchChangeControls() {
        context.startActivity(
            Intent(context, ChangeControlsActivity::class.java)
        )
    }

    fun launchChooseInputs(controlsWithInputs: ControlsWithInputs) {
        context.startActivity(
            Intent(context, ChooseInputsActivity::class.java)
                .putExtra(
                    ChooseInputsActivity.EXTRA_CONTROL,
                    controlsWithInputs.name
                )
        )
    }

    fun newGame() {
        context.startActivity(
            Intent(
                context,
                ChooseServerActivity::class.java
            )
        )
        context.finish()
    }

    fun endSession() {
        stopTrackingExercise(context)
        context.finish()
    }

    companion object {

    }
}
