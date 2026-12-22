// SPDX-FileCopyrightText: 2025 Neel B Parekh
// SPDX-License-Identifier: GPL-3.0-or-later

package com.justneel.pickleballtally.settings

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.justneel.pickleballtally.FakeSettingsStore
import com.justneel.pickleballtally.proto.Input
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class SettingsViewModelTest {
    private val store = FakeSettingsStore()
    private val viewModel = SettingsViewModel(ApplicationProvider.getApplicationContext(), store)
    private val settings get() = store.data.value

    @Test
    fun `assigning a gesture takes it away from its previous action`() {
        viewModel.changeControl(ControlsWithInputs.Undo, Input.SINGLE_TAP_TOP, registered = true)

        assertEquals(listOf(ControlsWithInputs.Undo), settings.getControlsForInput(Input.SINGLE_TAP_TOP))
        assertEquals(listOf(Input.SWIPE_FROM_TOP), settings.oppositeScoreInputList)
    }

    @Test
    fun `each action can be assigned a gesture and lose it again`() {
        for (control in ControlsWithInputs.entries) {
            viewModel.changeControl(control, Input.DOUBLE_TAP_TOP, registered = true)
            assertEquals(listOf(control), settings.getControlsForInput(Input.DOUBLE_TAP_TOP))

            viewModel.changeControl(control, Input.DOUBLE_TAP_TOP, registered = false)
            assertTrue(settings.getControlsForInput(Input.DOUBLE_TAP_TOP).isEmpty())
        }
    }

    @Test
    fun `assigning a gesture twice doesn't duplicate it`() {
        repeat(2) {
            viewModel.changeControl(ControlsWithInputs.Undo, Input.SWIPE_FROM_LEFT, registered = true)
        }
        assertEquals(1, settings.undoInputList.count { it == Input.SWIPE_FROM_LEFT })
    }

    @Test
    fun `each switch changes only its own setting`() {
        val before = settings

        viewModel.setShowTime(false)
        assertEquals(before.toBuilder().setShowTime(false).build(), settings)
        viewModel.setShowTime(true)

        viewModel.setShowHeartRate(false)
        assertEquals(before.toBuilder().setShowHeartRate(false).build(), settings)
        viewModel.setShowHeartRate(true)

        viewModel.enableVibrations(false)
        assertFalse(settings.vibrateOnInput)
        assertEquals(before.toBuilder().setVibrateOnInput(false).build(), settings)
    }

    @Test
    fun `every gesture and action has a label`() {
        val gestures = Input.entries - setOf(Input.UNKNOWN_INPUT, Input.UNRECOGNIZED)
        assertEquals(gestures.toSet(), INPUT_TO_STRING.keys)
        assertEquals(ControlsWithInputs.entries.toSet(), SETTING_CONTROL_STRING.keys)
    }
}
