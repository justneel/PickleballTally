// SPDX-FileCopyrightText: 2025 Neel B Parekh
// SPDX-License-Identifier: GPL-3.0-or-later

package com.justneel.pickleballtally.settings.changecontrols

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.ButtonDefaults
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import com.justneel.pickleballtally.Navigator
import com.justneel.pickleballtally.R
import com.justneel.pickleballtally.proto.TallySettings
import com.justneel.pickleballtally.settings.ControlsWithInputs
import com.justneel.pickleballtally.settings.SETTING_CONTROL_STRING
import com.justneel.pickleballtally.settings.SettingsViewModel
import com.justneel.pickleballtally.ui.theme.PickleballTallyTheme

class ChangeControlsUI(val viewModel: SettingsViewModel, val navigator: Navigator) {

    @Composable
    fun Render() {
        val settings = viewModel.settingsFlow.collectAsState(TallySettings.getDefaultInstance())

        val state = settings.value
        PickleballTallyTheme {
            Scaffold(
                timeText = {
                    if (state.showTime) {
                        TimeText(
                            timeTextStyle = MaterialTheme.typography.caption1.copy(color = MaterialTheme.colors.primary),
                        )
                    }
                },
                modifier = Modifier.fillMaxSize()
            ) {
                Render(state)
            }
        }
    }

    @Composable
    private fun Render(state: TallySettings) {
        ScalingLazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
        ) {
            item {
                Text(
                    text = stringResource(R.string.settings_inputs_header),
                    style = MaterialTheme.typography.title2
                )
            }

            for (control in ControlsWithInputs.entries) {
                item {
                    ControlWithInputsSettingItem(control)
                }
            }
        }
    }

    @Composable
    private fun ControlWithInputsSettingItem(controlsWithInputs: ControlsWithInputs) {
        Button(
            onClick = {
                navigator.launchChooseInputs(controlsWithInputs)
            },
            modifier = Modifier
                .fillMaxWidth()
                .size(ButtonDefaults.SmallButtonSize),
        ) {
            Text(
                text = stringResource(SETTING_CONTROL_STRING[controlsWithInputs]!!),
                style = MaterialTheme.typography.button,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
            )
        }
    }

}