package com.justneel.pickleballtally.chooseserver

import android.app.ComponentCaller
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.wear.ambient.AmbientLifecycleObserver
import androidx.wear.compose.foundation.lazy.AutoCenteringParams
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.ButtonDefaults
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import androidx.wear.compose.material.dialog.Alert
import androidx.wear.compose.material.dialog.Confirmation
import androidx.wear.compose.material.dialog.DialogDefaults
import com.justneel.pickleballtally.R
import com.justneel.pickleballtally.proto.TallySettings
import com.justneel.pickleballtally.scorekeeper.ScoreKeeperState
import com.justneel.pickleballtally.scorekeeper.Side
import com.justneel.pickleballtally.ui.theme.PickleballTallyTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ChooseServerActivity : ComponentActivity() {
    val viewModel: ChooseServerViewModel by viewModels()
    val ambientCallback = object : AmbientLifecycleObserver.AmbientLifecycleCallback { }
    private val ambientObserver = AmbientLifecycleObserver(this, ambientCallback)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        processIntent(intent)
        lifecycle.addObserver(ambientObserver)
        installSplashScreen()
        setContent {
            val state by viewModel.uiState.collectAsState()
            val settings by viewModel.settings.collectAsState(TallySettings.getDefaultInstance())
            PickleballTallyTheme {
                Scaffold(
                    timeText = {
                        TimeText(
                            timeTextStyle = MaterialTheme.typography.caption1.copy(color = MaterialTheme.colors.primary),
                        )
                    }
                ) {
                    if (state.showConfirmEndGameDialog) {
                        ConfirmEndTrackedExercise()
                    } else {
                        ChooseServingSideUI(state = state, settings = settings)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent, caller: ComponentCaller) {
        processIntent(intent)
    }

    private fun processIntent(intent: Intent) {
        Log.d(TAG, "processIntent: $intent")
        if (intent.getIntExtra(INTENT_KEY_END_GAME, 0) == INTENT_VALUE_END_GAME) {
            Log.d(TAG, "Finishing session")
            finish()
        }
    }

    @Composable
    private fun ChooseServingSideUI(state: ChooseServerState, settings: TallySettings) {
//        update this UI to not using a lazy column
        ScalingLazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
        ) {
            item {
                Text(
                    text = stringResource(R.string.choose_serving_side_title),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colors.onSurface,
                    style = MaterialTheme.typography.title3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                )
            }
            item {
                Button(
                    onClick = { viewModel.chooseServingSide(Side.OPPOSING) },
                    modifier = Modifier.fillMaxWidth().size(ButtonDefaults.SmallButtonSize)
                ) {
                    Text(
                        text = stringResource(R.string.opposing_side_selection),
                        color = MaterialTheme.colors.onPrimary,
                        style = MaterialTheme.typography.button,
                    )
                }
            }
            item {
                Button(
                    onClick = { viewModel.chooseServingSide(Side.LOCAL) },
                    modifier = Modifier.fillMaxWidth().size(ButtonDefaults.SmallButtonSize)
                ) {
                    Text(
                        text = stringResource(R.string.local_side_selection),
                        color = MaterialTheme.colors.onPrimary,
                        style = MaterialTheme.typography.button,
                    )
                }
            }

            if (state.exerciseTrackingStarted) {
                item {
                    Button(
                        onClick = { viewModel.maybeEndTrackedExercise() },
                        modifier = Modifier.fillMaxWidth().size(ButtonDefaults.SmallButtonSize)
                    ) {
                        Text(
                            text = stringResource(R.string.end_tracked_exercise),
                            color = MaterialTheme.colors.onPrimary,
                            style = MaterialTheme.typography.button,
                        )
                    }
                }
            }

            item {
                IconButton(
                    onClick = { viewModel.openSettings() },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.Settings, contentDescription = "", tint = MaterialTheme.colors.primary)
                }
            }
        }
    }

    @Composable
    private fun ConfirmEndTrackedExercise() {
        Alert(
            title = { Text(text = stringResource(R.string.end_session_confirmation_title), textAlign = TextAlign.Center) },
            negativeButton = {
                Button(
                    colors = ButtonDefaults.secondaryButtonColors(),
                    onClick = {
                        viewModel.cancelEndTrackedExercise()
                    }
                ) {
                    Text(stringResource(R.string.btn_decline))
                }
            },
            positiveButton = {
                Button(
                    onClick = {
                        viewModel.endTrackedExercise()
                    }
                ) {
                    Text(stringResource(R.string.btn_confirm))
                }
            },
        )
    }

    companion object {
        private val TAG = "ChooseServerActivity"

        val INTENT_KEY_END_GAME = "endGame"
        val INTENT_VALUE_END_GAME = 1
    }
}