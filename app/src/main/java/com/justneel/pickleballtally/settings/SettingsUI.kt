package com.justneel.pickleballtally.settings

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
import androidx.wear.compose.material.Text
import com.justneel.pickleballtally.R
import com.justneel.pickleballtally.proto.TallySettings

class SettingsUI(val viewModel: SettingsViewModel) {

    @Composable
    fun Render() {
        val settings = viewModel.settingsFlow.collectAsState(TallySettings.getDefaultInstance())

        ScalingLazyColumn(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
        ) {
            item {
                Text(
                    text = stringResource(R.string.title_activity_settings),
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
                viewModel.launchSettingsInput(controlsWithInputs)
            },
            modifier = Modifier.fillMaxWidth().size(ButtonDefaults.SmallButtonSize),
        ) {
            Text(
                text = stringResource(SETTING_CONTROL_STRING[controlsWithInputs]!!),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth().padding(horizontal = 8.dp)
            )
        }
    }
}