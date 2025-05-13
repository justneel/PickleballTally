package com.justneel.pickleballtally.scorekeeper

import android.content.Context
import android.os.CombinedVibration
import android.os.VibrationEffect
import android.os.VibratorManager
import androidx.datastore.core.DataStore
import com.justneel.pickleballtally.proto.TallySettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class VibrationEvent {
    MaybeNewGame,
    NewGame,
    Undo,
    LocalScore,
    OpposingScore,
    OpposingScore_ChangeServer,
    OpposingScore_SideOut
}

class ScoreKeeperVibrations(
    context: Context,
    settingsStore: DataStore<TallySettings>,
    private val scope: CoroutineScope,
) {
    private val vibratorManager =
        context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
    private val vibrator = vibratorManager.defaultVibrator
    private val settings = settingsStore.data


    fun vibrate(event: VibrationEvent) {
        scope.launch {
            if (settings.first().vibrateOnInput) {
                val vibration = when (event) {
                    VibrationEvent.MaybeNewGame -> {
                        VibrationEffect.startComposition()
                            .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_FALL)
                            .compose()
                    }

                    VibrationEvent.NewGame -> {
                        VibrationEffect.startComposition()
                            .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK)
                            .compose()
                    }

                    VibrationEvent.Undo -> {
                        VibrationEffect.startComposition()
                            .addPrimitive(VibrationEffect.Composition.PRIMITIVE_SPIN)
                            .compose()
                    }

                    VibrationEvent.LocalScore,
                    VibrationEvent.OpposingScore,
                    VibrationEvent.OpposingScore_ChangeServer,
                    VibrationEvent.OpposingScore_SideOut -> {
                        VibrationEffect.startComposition()
                            .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE)
                            .compose()
                    }


                    else -> null
                }

                vibration?.let {
                    vibrator.vibrate(it)
                }
            }
        }
    }
}