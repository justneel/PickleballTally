// SPDX-FileCopyrightText: 2025 Neel B Parekh
// SPDX-License-Identifier: GPL-3.0-or-later

package com.justneel.pickleballtally.scorekeeper

import android.content.Context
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
                val primitive = when (event) {
                    VibrationEvent.MaybeNewGame -> VibrationEffect.Composition.PRIMITIVE_QUICK_FALL
                    VibrationEvent.NewGame -> VibrationEffect.Composition.PRIMITIVE_CLICK
                    VibrationEvent.Undo -> VibrationEffect.Composition.PRIMITIVE_SPIN

                    VibrationEvent.LocalScore,
                    VibrationEvent.OpposingScore,
                    VibrationEvent.OpposingScore_ChangeServer,
                    VibrationEvent.OpposingScore_SideOut -> VibrationEffect.Composition.PRIMITIVE_QUICK_RISE
                }

                // Watches silently ignore compositions that use primitives they don't support.
                val vibration = if (vibrator.areAllPrimitivesSupported(primitive)) {
                    VibrationEffect.startComposition().addPrimitive(primitive).compose()
                } else {
                    VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
                }
                vibrator.vibrate(vibration)
            }
        }
    }
}