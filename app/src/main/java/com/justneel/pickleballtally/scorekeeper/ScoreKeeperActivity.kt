package com.justneel.pickleballtally.scorekeeper

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.PowerManager
import android.util.Log
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.wear.ambient.AmbientLifecycleObserver
import com.justneel.pickleballtally.HeartRateModel
import com.justneel.pickleballtally.Navigator
import com.justneel.pickleballtally.proto.Input
import com.justneel.pickleballtally.service.startTrackingExercise
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ScoreKeeperActivity : ComponentActivity() {
    lateinit var wakeLock: PowerManager.WakeLock

    val scoreKeeperViewModel: ScoreKeeperViewModel by viewModels()
    val heartViewModel: HeartRateModel by viewModels()
    val navigator = Navigator(this)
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(android.R.style.Theme_DeviceDefault)

        wakeLock = (getSystemService(Context.POWER_SERVICE) as PowerManager).run {
            newWakeLock(PowerManager.FULL_WAKE_LOCK, "Pickleball:Score")
        }
        lifecycle.addObserver(ambientObserver)

        val ui = ScoreKeeperUI(scoreKeeperViewModel, heartViewModel, navigator)

        onBackPressedDispatcher.addCallback(object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                scoreKeeperViewModel.processInput(Input.SWIPE_FROM_LEFT)
            }
        })

        startTrackingExercise(this)

        processIntent(intent)
        checkForBodySensorPermission()
        setContent {
            ui.Render()
        }
    }

    override fun onPause() {
        super.onPause()
        heartViewModel.onPause()
        scoreKeeperViewModel.navigator = null
        wakeLock.release()

    }
    override fun onResume() {
        super.onResume()
        heartViewModel.onResume()
        scoreKeeperViewModel.navigator = navigator
        wakeLock.acquire(10*60*1000L /*10 minutes*/)
    }

    fun checkForBodySensorPermission() {
        when {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.BODY_SENSORS
            ) == PackageManager.PERMISSION_GRANTED -> {
                heartViewModel.onResume()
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
            heartViewModel.onResume()
        }
    }

    fun processIntent(intent: Intent) {
        val startingServerInt = intent.getIntExtra(INTENT_KEY_STARTING_SERVER, -1)
        if (startingServerInt == -1) {
            throw IllegalArgumentException()
        }
        scoreKeeperViewModel.startNewGame(Side.entries[startingServerInt])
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
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyLongPress(keyCode: Int, event: KeyEvent?): Boolean {
        Log.e("NEEL", "onKeyLongPress: $keyCode")
        return super.onKeyLongPress(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        Log.e("NEEL", "onKeyUp: $keyCode")
        return super.onKeyUp(keyCode, event)
    }

    override fun onDestroy() {
        super.onDestroy()
        lifecycle.removeObserver(ambientObserver)
    }

    companion object {
        const val INTENT_KEY_STARTING_SERVER = "starting_server"

        private const val REQUEST_PERMISSION_REQUEST_CODE = 1
    }
}
