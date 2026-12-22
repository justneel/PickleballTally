// SPDX-FileCopyrightText: 2025 Neel B Parekh
// SPDX-License-Identifier: GPL-3.0-or-later

package com.justneel.pickleballtally.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Switch
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import androidx.wear.compose.material.ToggleChip
import androidx.wear.compose.material.ToggleChipDefaults
import com.justneel.pickleballtally.Navigator
import com.justneel.pickleballtally.R
import com.justneel.pickleballtally.proto.TallySettings
import com.justneel.pickleballtally.service.EXERCISE_LOGGING_ENABLED
import com.justneel.pickleballtally.ui.theme.PickleballTallyTheme

class SettingsUI(val viewModel: SettingsViewModel, val navigator: Navigator) {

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
                modifier = Modifier.fillMaxSize(),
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
                    text = stringResource(R.string.title_activity_settings),
                    style = MaterialTheme.typography.title2
                )
            }

            item {
                Button(
                    onClick = { navigator.launchChangeControls() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.settings_inputs_header),
                        style = MaterialTheme.typography.button,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                    )
                }
            }

            item {
                Option(
                    label = R.string.option_show_time,
                    checked = state.showTime,
                    onChange = { viewModel.setShowTime(it) })
            }

            item {
                Option(
                    label = R.string.option_show_heartrate,
                    checked = state.showHeartRate,
                    onChange = { viewModel.setShowHeartRate(it) }
                )
            }

            item {
                Option(
                    label = R.string.option_vibrate,
                    checked = state.vibrateOnInput,
                    onChange = { viewModel.enableVibrations(it) }
                )
            }

            if (EXERCISE_LOGGING_ENABLED) {
                item {
                    Option(
                        label = R.string.option_log_exercise,
                        secondaryLabelId = R.string.logged_exercise_explanation,
                        checked = state.logExercise,
                        onChange = { viewModel.setLogExercise(it) }
                    )
                }
            }
        }
    }

    @Composable
    private fun Option(
        @StringRes label: Int,
        @StringRes secondaryLabelId: Int? = null,
        checked: Boolean,
        onChange: (Boolean) -> Unit
    ) {
        ToggleChip(
            label = {
                Text(
                    text = stringResource(label),
                    style = MaterialTheme.typography.button,
                )
            },
            secondaryLabel = {
                if (secondaryLabelId != null) {
                    Text(
                        text = stringResource(secondaryLabelId),
                        style = MaterialTheme.typography.caption3,
                    )
                } else {
                    null
                }
            },
            checked = checked,
            colors =
                ToggleChipDefaults.toggleChipColors(
                    uncheckedToggleControlColor = ToggleChipDefaults.SwitchUncheckedIconColor
                ),
            toggleControl = {
                Switch(
                    checked = checked,
                )
            },
            onCheckedChange = onChange,
            modifier = Modifier.fillMaxWidth()
        )
    }
}