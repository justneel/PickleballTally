package com.justneel.pickleballtally.service

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log
import androidx.health.services.client.HealthServices

class TrackExcerciseService : Service() {
    val healthClient = HealthServices.getClient(this /*context*/)
    val exerciseClient = healthClient.exerciseClient

    override fun onBind(intent: Intent?): IBinder? {
//        intent?.getBooleanExtra(INTENT_EXTRA_START_EXERCISE, false)?.let { track ->
//
//        }
        return null
    }

    fun startTrackingExercise() {
        Log.d(TAG, "Starting exercise")
    }

    fun endExercise() {
        Log.d(TAG, "Stopping exercise")
    }

    fun prepare() {

//        lifecycleScope.launch {
//            val capabilities = exerciseClient.getCapabilitiesAsync().await()
//            if (ExerciseType.RUNNING in capabilities.supportedExerciseTypes) {
//                runningCapabilities =
//                    capabilities.getExerciseTypeCapabilities(ExerciseType.RUNNING)
//            }
//        }
    }

    companion object {
        private val TAG = "TrackExerciseService"
        val INTENT_EXTRA_START_EXERCISE = "startTracking"
    }
}

//fun supports