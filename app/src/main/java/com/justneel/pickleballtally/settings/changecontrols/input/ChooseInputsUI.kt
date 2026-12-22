// SPDX-FileCopyrightText: 2025 Neel B Parekh
// SPDX-License-Identifier: GPL-3.0-or-later

package com.justneel.pickleballtally.settings.changecontrols.input

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.material.Checkbox
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.ToggleChip
import androidx.wear.compose.material.ToggleChipDefaults
import com.justneel.pickleballtally.proto.Input
import com.justneel.pickleballtally.proto.TallySettings
import com.justneel.pickleballtally.settings.ControlsWithInputs
import com.justneel.pickleballtally.settings.INPUT_TO_STRING
import com.justneel.pickleballtally.settings.SETTING_CONTROL_STRING
import com.justneel.pickleballtally.settings.SettingsViewModel
import com.justneel.pickleballtally.settings.getControlsForInput
import com.justneel.pickleballtally.settings.isSelected

class ChooseInputsUI(val viewModel: SettingsViewModel) {

    @Composable
    fun Render(current: ControlsWithInputs) {
        val settings = viewModel.settingsFlow.collectAsState(TallySettings.getDefaultInstance()).value

        ScalingLazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp)
        ) {
            for (input in Input.entries) {
                if (!DO_NOT_SHOW_INPUTS.contains(input)) {
                    item {
                        InputOption(settings, current, input)
                    }
                }
            }
        }
    }

    @Composable
    fun InputOption(settings: TallySettings, current: ControlsWithInputs, input: Input) {

        ToggleChip(
            checked = settings.isSelected(current, input),
            label = {
                Text(
                    text = stringResource(
                        INPUT_TO_STRING[input]
                            ?: throw IllegalStateException("No string found for $input")
                    ),
                    style = MaterialTheme.typography.button,
                )
            },
            secondaryLabel = {
                val otherControls = settings.getControlsForInput(input).filter { it != current }
                if (otherControls.isNotEmpty()) {
                    Text(
                        text = otherControls.convertToString(),
                        style = MaterialTheme.typography.caption3,
                    )
                }
            },
            colors =
                ToggleChipDefaults.toggleChipColors(
                    uncheckedToggleControlColor = ToggleChipDefaults.SwitchUncheckedIconColor
                ),
            onCheckedChange = { newValue -> viewModel.changeControl(current, input, newValue)},
            toggleControl = {
                Checkbox(
                    checked = settings.isSelected(current, input),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            modifier = Modifier.fillMaxWidth()
        )
    }

    @Composable
    private fun List<ControlsWithInputs>.convertToString() : String {
        val stringBuilder = StringBuilder()
        this.forEach {
            if (stringBuilder.isNotEmpty()) {
                stringBuilder.append(", ")
            }
            stringBuilder.append(stringResource(SETTING_CONTROL_STRING[it]!!))
        }
        return stringBuilder.toString()
    }

    companion object {
        private val DO_NOT_SHOW_INPUTS = listOf(Input.UNKNOWN_INPUT, Input.UNRECOGNIZED)
    }
}