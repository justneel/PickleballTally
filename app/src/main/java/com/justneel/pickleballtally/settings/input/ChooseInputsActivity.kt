package com.justneel.pickleballtally.settings.input

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.wear.compose.material.Scaffold
import com.justneel.pickleballtally.settings.ControlsWithInputs
import com.justneel.pickleballtally.settings.SettingsViewModel
import com.justneel.pickleballtally.ui.theme.PickleballTallyTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ChooseInputsActivity : ComponentActivity() {
    val viewModel: SettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PickleballTallyTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) {
//                    val e =
                    Log.e("NEEL", "${intent.extras?.getString(EXTRA_CONTROL)}")
                    ChooseInputsUI(viewModel).Render(
                        ControlsWithInputs.valueOf(
                            intent.extras?.getString(
                                EXTRA_CONTROL
                            ) ?: throw IllegalArgumentException()
                        )
                    )
                }
            }
        }
    }

    companion object {
        val EXTRA_CONTROL = "control"
    }
}
