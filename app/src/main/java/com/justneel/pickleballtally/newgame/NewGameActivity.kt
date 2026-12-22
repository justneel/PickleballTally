// SPDX-FileCopyrightText: 2025 Neel B Parekh
// SPDX-License-Identifier: GPL-3.0-or-later

package com.justneel.pickleballtally.newgame

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewModelScope
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.ButtonDefaults
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import androidx.wear.compose.material.dialog.Alert
import androidx.wear.compose.material.dialog.DialogDefaults
import com.justneel.pickleballtally.Navigator
import com.justneel.pickleballtally.R
import com.justneel.pickleballtally.service.TrackExerciseConnection
import com.justneel.pickleballtally.ui.theme.PickleballTallyTheme
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.getValue

data class NewGameState(
    val exerciseTrackingStarted: Boolean = false,

    val showConfirmEndSession: Boolean = false,
)

@HiltViewModel
class NewGameViewModel @Inject constructor(
    @ApplicationContext val context: Context,
    val serviceConnection: TrackExerciseConnection,
): ViewModel() {

    private val uiStateFlow = MutableStateFlow(NewGameState())
    val uiState: StateFlow<NewGameState> = uiStateFlow.asStateFlow()

    init {
        viewModelScope.launch {
            serviceConnection.serviceFlow.collect { service ->
                Log.d(TAG, "Got service: $service")
                viewModelScope.launch {
                    service?.exerciseStartedState?.collect { newState ->
                        Log.d(TAG, "updated exercise tracking state: $newState")
                        uiStateFlow.update { it.copy(exerciseTrackingStarted = newState) }
                    }
                }
            }
        }
    }

    companion object {
        private const val TAG = "NewGameViewModel"
    }

    fun undoCancelSession() {
        uiStateFlow.update { oldState ->
            oldState.copy(showConfirmEndSession = false)
        }
    }

    fun onEndSessionClicked() {
        uiStateFlow.update { oldState ->
            oldState.copy(showConfirmEndSession = true)
        }
    }
}

@AndroidEntryPoint
class NewGameActivity : ComponentActivity() {
    val navigator = Navigator(this)
    val viewModel : NewGameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PickleballTallyTheme {
                androidx.wear.compose.material.Scaffold(
                    timeText = {
                        TimeText(
                            timeTextStyle = MaterialTheme.typography.body1.copy(color = MaterialTheme.colors.primary),
                        )
                    }
                ) {
                    val state by viewModel.uiState.collectAsState()
                    if (state.showConfirmEndSession) {
                        ConfirmEndSession()
                    } else {
                        ConfirmNewGame()
                    }
                }
            }
        }
    }

    fun cancelNewGame() {
        finish()
    }

    @Composable
    private fun ConfirmNewGame() {
        ScalingLazyColumn(
            state = rememberScalingLazyListState(),
            autoCentering = null,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Text(
                    text = stringResource(R.string.new_game_confirmation),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 8.dp)
                )
            }
            item {
                Row {
                    Button(
                        colors = ButtonDefaults.secondaryButtonColors(),
                        onClick = { cancelNewGame() }
                    ) {
                        Text(stringResource(R.string.btn_decline))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = { navigator.newGame()}
                    ) {
                        Text(stringResource(R.string.btn_confirm))
                    }
                }
            }
            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
            item {
                Button(
                    onClick = { viewModel.onEndSessionClicked() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .size(ButtonDefaults.ExtraSmallButtonSize)
                ) {
                    Text(
                        text = stringResource(R.string.end_tracked_exercise),
                        color = MaterialTheme.colors.onPrimary,
                        style = MaterialTheme.typography.button,
                    )
                }
            }
        }
    }

    @Composable
    private fun ConfirmEndSession() {
        Alert(
            title = {
                Text(
                    text = stringResource(R.string.end_session_confirmation_title),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            negativeButton = {
                Button(
                    colors = ButtonDefaults.secondaryButtonColors(),
                    onClick = { viewModel.undoCancelSession() }
                ) {
                    Text(stringResource(R.string.btn_decline))
                }
            },
            positiveButton = {
                Button(
                    onClick = { navigator.endSession() }
                ) {
                    Text(stringResource(R.string.btn_confirm))
                }
            }
        ) { }
    }

    companion object {
        private val TAG = NewGameActivity::class.java.simpleName
    }
}