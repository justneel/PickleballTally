package com.justneel.pickleballtally

import android.content.Context
import android.content.Intent
import com.justneel.pickleballtally.chooseserver.ChooseServerActivity
import com.justneel.pickleballtally.scorekeeper.ScoreKeeperActivity
import com.justneel.pickleballtally.scorekeeper.ScoreKeeperState
import com.justneel.pickleballtally.scorekeeper.Side
import com.justneel.pickleballtally.settings.ControlsWithInputs
import com.justneel.pickleballtally.settings.SettingsActivity
import com.justneel.pickleballtally.settings.changecontrols.ChangeControlsActivity
import com.justneel.pickleballtally.settings.changecontrols.input.ChooseInputsActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class Navigator @Inject constructor(@ApplicationContext private val context: Context) {

    fun launchScoreKeeper(serving: Side) {
        context.startActivity(
            Intent(context, ScoreKeeperActivity::class.java)
                .putExtra(
                    ScoreKeeperActivity.INTENT_KEY_STARTING_SERVER,
                    serving.ordinal
                )
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun launchSettings() {
        context.startActivity(
            Intent(context, SettingsActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun launchChangeControls() {
        context.startActivity(
            Intent(context, ChangeControlsActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun launchChooseInputs(controlsWithInputs: ControlsWithInputs) {
        context.startActivity(
            Intent(context, ChooseInputsActivity::class.java)
                .putExtra(
                    ChooseInputsActivity.EXTRA_CONTROL,
                    controlsWithInputs.name
                )
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun newGame() {
        context.startActivity(
            Intent(
                context,
                ChooseServerActivity::class.java
            )
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        )
    }

    companion object {

    }
}