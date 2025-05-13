package com.justneel.pickleballtally.settings

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.TimeText
import com.justneel.pickleballtally.ui.theme.PickleballTallyTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class SettingsActivity : ComponentActivity() {
    val viewModel: SettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PickleballTallyTheme {
                Scaffold(
                    timeText = {
                        TimeText(
                            timeTextStyle = MaterialTheme.typography.caption1.copy(color = MaterialTheme.colors.primary),
                        )
                    },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    SettingsUI(viewModel).Render()
                }
            }
        }
    }
}