package com.justneel.pickleballtally.chooseserver

import android.app.ComponentCaller
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.wear.ambient.AmbientLifecycleObserver
import androidx.wear.compose.foundation.CurvedDirection
import androidx.wear.compose.foundation.CurvedLayout
import androidx.wear.compose.foundation.CurvedModifier
import androidx.wear.compose.foundation.CurvedTextStyle
import androidx.wear.compose.foundation.background
import androidx.wear.compose.foundation.curvedRow
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.ScalingLazyListAnchorType
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.foundation.padding
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.ButtonDefaults
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import androidx.wear.compose.material.curvedText
import androidx.wear.compose.material.dialog.Alert
import com.justneel.pickleballtally.Navigator
import com.justneel.pickleballtally.R
import com.justneel.pickleballtally.proto.TallySettings
import com.justneel.pickleballtally.scorekeeper.Side
import com.justneel.pickleballtally.ui.theme.PickleballTallyTheme
import com.justneel.pickleballtally.ui.theme.onTertiaryDark
import com.justneel.pickleballtally.ui.theme.tertiaryDark
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ChooseServerActivity : ComponentActivity() {
    val navigator = Navigator(this)

    val viewModel: ChooseServerViewModel by viewModels()

    val ambientCallback = object : AmbientLifecycleObserver.AmbientLifecycleCallback {}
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
                Scaffold {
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
        val curvedText = stringResource(R.string.choose_serving_side_title)
        val textStyle =
            CurvedTextStyle(MaterialTheme.typography.caption1)

        CurvedLayout {
            curvedRow(
                modifier = CurvedModifier.padding(2.dp)
            ) {
                curvedText(
                    text = curvedText,
                    style = textStyle,
                    modifier = CurvedModifier.padding(angular = 4.dp)
                )
            }
        }
        ScalingLazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
//            state = rememberScalingLazyListState(initialCenterItemScrollOffset = -32),
            anchorType = ScalingLazyListAnchorType.ItemStart,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
//            item {
////                Spacer(modifier = Modifier.fillMaxWidth().height(1.dp))
//            }
            item {
                Button(
                    onClick = { navigator.launchScoreKeeper(Side.OPPOSING) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .size(ButtonDefaults.SmallButtonSize)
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
                    onClick = { navigator.launchScoreKeeper(Side.LOCAL) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .size(ButtonDefaults.SmallButtonSize)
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
                    Spacer(modifier = Modifier.height(8.dp))
                }
                item {
                    Button(
                        onClick = { viewModel.maybeEndTrackedExercise() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .size(ButtonDefaults.SmallButtonSize)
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
                    onClick = { navigator.launchSettings() },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        Icons.Filled.Settings,
                        contentDescription = "",
                        tint = MaterialTheme.colors.primary
                    )
                }
            }
        }
    }

    @Composable
    private fun ConfirmEndTrackedExercise() {
        Alert(
            title = {
                Text(
                    text = stringResource(R.string.end_session_confirmation_title),
                    textAlign = TextAlign.Center
                )
            },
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
                        navigator.endSession()
                    }
                ) {
                    Text(stringResource(R.string.btn_confirm))
                }
            },
        )
    }

    companion object {
        private const val TAG = "ChooseServerActivity"

        const val INTENT_KEY_END_GAME = "endGame"
        const val INTENT_VALUE_END_GAME = 1
    }
}