package com.justneel.pickleballtally.scorekeeper

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.health.connect.HealthPermissions
import android.os.Bundle
import android.util.Log
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.wear.ambient.AmbientLifecycleObserver
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.TimeText
import com.justneel.pickleballtally.HeartRateModel
import com.justneel.pickleballtally.proto.Input
import com.justneel.pickleballtally.ui.theme.PickleballTallyTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ScoreKeeperActivity : ComponentActivity() {
    val scoreKeeperViewModel : ScoreKeeperViewModel by viewModels()
    val heartViewModel : HeartRateModel by viewModels()

    val ambientCallback = object : AmbientLifecycleObserver.AmbientLifecycleCallback {
        override fun onEnterAmbient(ambientDetails: AmbientLifecycleObserver.AmbientDetails) {
        }

        override fun onExitAmbient() {
            // ... Called when leaving ambient mode, back into interactive mode.
        }

        override fun onUpdateAmbient() {
            // ... Called by the system in order to allow the app to periodically
            // update the display while in ambient mode. Typically the system will
            // call this every 60 seconds.
        }
    }
    private val ambientObserver = AmbientLifecycleObserver(this, ambientCallback)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        setTheme(android.R.style.Theme_DeviceDefault)
        lifecycle.addObserver(ambientObserver)

        val ui = ScoreKeeperUI(scoreKeeperViewModel, heartViewModel)

        onBackPressedDispatcher.addCallback(object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                scoreKeeperViewModel.processInput(Input.SWIPE_FROM_LEFT)
            }
        })

        processIntent(intent)
        checkForBodySensorPermission()
        setContent {
            PickleballTallyTheme {
                Scaffold(
                    timeText = { TimeText() }
                ) {
                    ui.Render()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        heartViewModel.registerListener()
    }

    fun checkForBodySensorPermission() {

        when {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.BODY_SENSORS
            ) == PackageManager.PERMISSION_GRANTED -> {
                heartViewModel.registerListener()
            }

            else -> {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.BODY_SENSORS),
                    REQUEST_PERMISSION_REQUEST_CODE
                )
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
        deviceId: Int
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults, deviceId)
        if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            heartViewModel.registerListener()
        }
    }

    fun processIntent(intent: Intent) {
        val startingServerInt = intent.getIntExtra(INTENT_KEY_STARTING_SERVER, -1)
        if (startingServerInt == -1) {
            throw IllegalArgumentException()
        }
        Log.e("NEEL", "intent using $startingServerInt")
        scoreKeeperViewModel.startNewGame(ScoreKeeperState.Side.entries[startingServerInt])
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        processIntent(intent)
    }

    override fun onBackPressed() {
        Log.e("NEEL", "onBackPressed")
        super.onBackPressed()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        Log.e("NEEL", "onKeyDown: $keyCode")
        return true
//        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyLongPress(keyCode: Int, event: KeyEvent?): Boolean {
        Log.e("NEEL", "onKeyLongPress: $keyCode")
        return true
//        return super.onKeyLongPress(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        Log.e("NEEL", "onKeyUp: $keyCode")
        return true
//        return super.onKeyUp(keyCode, event)
    }

    override fun onDestroy() {
        super.onDestroy()
        lifecycle.removeObserver(ambientObserver)
    }

    companion object {
        val INTENT_KEY_STARTING_SERVER = "starting_server"

        private val REQUEST_PERMISSION_REQUEST_CODE = 1
    }
}
