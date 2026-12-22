// SPDX-FileCopyrightText: 2025 Neel B Parekh
// SPDX-License-Identifier: GPL-3.0-or-later

package com.justneel.pickleballtally.scorekeeper

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.wear.ambient.AmbientLifecycleObserver
import com.justneel.pickleballtally.HEART_RATE_PERMISSION
import com.justneel.pickleballtally.HeartRateModel
import com.justneel.pickleballtally.Navigator
import com.justneel.pickleballtally.OngoingNotificationManager
import com.justneel.pickleballtally.proto.Input
import com.justneel.pickleballtally.service.startTrackingExercise
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ScoreKeeperActivity : ComponentActivity() {
    val scoreKeeperViewModel: ScoreKeeperViewModel by viewModels()
    val heartViewModel: HeartRateModel by viewModels()
    val navigator = Navigator(this)

    @Inject
    lateinit var ongoingNotificationManager: OngoingNotificationManager

    val ambientCallback = object : AmbientLifecycleObserver.AmbientLifecycleCallback {
        override fun onEnterAmbient(ambientDetails: AmbientLifecycleObserver.AmbientDetails) {
            scoreKeeperViewModel.setDimMode(true)
        }

        override fun onExitAmbient() {
            // ... Called when leaving ambient mode, back into interactive mode.
            scoreKeeperViewModel.setDimMode(false)
        }

        override fun onUpdateAmbient() {
            // ... Called by the system in order to allow the app to periodically
            // update the display while in ambient mode. Typically the system will
            // call this every 60 seconds.
        }
    }
    private val ambientObserver = AmbientLifecycleObserver(this, ambientCallback)

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            // onResume() handles the heart rate permission.
            ongoingNotificationManager.startOngoingActivity(OngoingNotificationManager.OngoingNotificationActivity.InGame)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(android.R.style.Theme_DeviceDefault)

        // The view model already has a game if the system recreated this activity, for example after
        // a font size change.
        val hasGame = scoreKeeperViewModel.uiState.value.servingSide != Side.UNKNOWN
        if (!hasGame && !processIntent(intent)) {
            navigator.newGame()
            return
        }

        lifecycle.addObserver(ambientObserver)

        val ui = ScoreKeeperUI(scoreKeeperViewModel, heartViewModel, navigator)

        onBackPressedDispatcher.addCallback(object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                scoreKeeperViewModel.processInput(Input.SWIPE_FROM_LEFT)
            }
        })

        startTrackingExercise(this)

        lifecycleScope.launch { requestMissingPermissions() }
        ongoingNotificationManager.startOngoingActivity(OngoingNotificationManager.OngoingNotificationActivity.InGame)
        setContent {
            ui.Render()
        }
    }

    override fun onPause() {
        super.onPause()
        heartViewModel.onPause()
        scoreKeeperViewModel.navigator = null

    }
    override fun onResume() {
        super.onResume()
        heartViewModel.onResume()
        scoreKeeperViewModel.navigator = navigator
    }

    private suspend fun requestMissingPermissions() {
        val permissions = buildList {
            if (scoreKeeperViewModel.settings.first().showHeartRate) {
                add(HEART_RATE_PERMISSION)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (permissions.isNotEmpty()) {
            permissionLauncher.launch(permissions.toTypedArray())
        }
    }

    /** Starts the game that [intent] describes. Returns false if it doesn't describe one. */
    private fun processIntent(intent: Intent): Boolean {
        val servingSide = Side.entries.getOrNull(intent.getIntExtra(INTENT_KEY_STARTING_SERVER, -1))
        if (servingSide == null || servingSide == Side.UNKNOWN) {
            return false
        }
        scoreKeeperViewModel.startNewGame(servingSide)
        return true
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Tapping the ongoing notification sends an intent with no server: keep the current game.
        processIntent(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        lifecycle.removeObserver(ambientObserver)
        if (isFinishing) {
            ongoingNotificationManager.endOngoingActivity()
        }
    }

    companion object {
        const val INTENT_KEY_STARTING_SERVER = "starting_server"
    }
}
