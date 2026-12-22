// SPDX-FileCopyrightText: 2025 Neel B Parekh
// SPDX-License-Identifier: GPL-3.0-or-later

package com.justneel.pickleballtally.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import android.util.Log
import androidx.health.services.client.ExerciseClient
import androidx.health.services.client.ExerciseUpdateCallback
import androidx.health.services.client.HealthServices
import androidx.health.services.client.HealthServicesClient
import androidx.health.services.client.data.Availability
import androidx.health.services.client.data.DataType
import androidx.health.services.client.data.ExerciseConfig
import androidx.health.services.client.data.ExerciseLapSummary
import androidx.health.services.client.data.ExerciseType
import androidx.health.services.client.data.ExerciseType.Companion.TENNIS
import androidx.health.services.client.data.ExerciseUpdate
import androidx.health.services.client.endExercise
import androidx.health.services.client.prepareExercise
import androidx.health.services.client.startExercise
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.temporal.TemporalUnit

@AndroidEntryPoint
class TrackExerciseService : Service() {
    private val exerciseStartedFlow = MutableStateFlow(false)
    val exerciseStartedState: StateFlow<Boolean> = exerciseStartedFlow.asStateFlow()

    private val heartRateFlow = MutableStateFlow<Double>(0.0)
    val heartRateState = heartRateFlow.asStateFlow()

    private val job = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.IO + job)
    private val binder = LocalBinder()

    private lateinit var healthClient : HealthServicesClient
    private lateinit var exerciseClient : ExerciseClient


    private val callback = object : ExerciseUpdateCallback {
        override fun onExerciseUpdateReceived(update: ExerciseUpdate) {
            update.activeDurationCheckpoint?.activeDuration?.let {
                Log.d(TAG, "Exercise duration: ${it.seconds} state: ${update.exerciseStateInfo.state}")
            }
            heartRateFlow.update { prev ->
                update.latestMetrics.getData(DataType.HEART_RATE_BPM).lastOrNull()?.value ?: prev
            }
        }

        override fun onLapSummaryReceived(lapSummary: ExerciseLapSummary) {}

        override fun onRegistered() {
            Log.d(TAG, "Registered ExerciseUpdateCallback")
        }

        override fun onRegistrationFailed(throwable: Throwable) {
            Log.e(TAG, "Failed to register ExerciseUpdateCallback", throwable)
        }

        override fun onAvailabilityChanged(
            dataType: DataType<*, *>,
            availability: Availability
        ) {}
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "onCreate")
        healthClient = HealthServices.getClient(this /*context*/)
        exerciseClient = healthClient.exerciseClient
        exerciseClient.setUpdateCallback(callback)
    }

    override fun onDestroy() {
        super.onDestroy()
        job.cancel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "onStartCommand: $intent")
        intent?.let {
            val command = intent.getIntExtra(INTENT_COMMAND_KEY, INTENT_COMMAND_STOP_EXERCISE)
            when (command) {
                INTENT_COMMAND_START_EXERCISE -> startTrackingExercise()
                INTENT_COMMAND_STOP_EXERCISE -> endExercise()
            }
        }

        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? {
        Log.d(TAG, "onBind: $intent")
        return binder
    }

    private fun startTrackingExercise() {
        Log.d(TAG, "Starting exercise")

        scope.launch {
            if (exerciseStartedFlow.value) {
                Log.d(TAG, "Exercise already started, not restarting")
                return@launch
            }
            val config = ExerciseConfig(
                exerciseType = ExerciseType.WORKOUT,
                dataTypes = setOf(DataType.HEART_RATE_BPM),
                isAutoPauseAndResumeEnabled = false,
                isGpsEnabled = false,
            )
            exerciseClient.startExercise(config)
            exerciseStartedFlow.update { true }
            Log.d(TAG, "Exercise started")
        }
    }

    private fun endExercise() {
        Log.d(TAG, "Stopping exercise")

        scope.launch {
            if (!exerciseStartedFlow.value) {
                return@launch
            }
            exerciseClient.endExercise()
            exerciseStartedFlow.update { false }
            stopSelf()
        }
    }

    inner class LocalBinder : Binder() {
        fun getService(): TrackExerciseService = this@TrackExerciseService
    }

    companion object {
        private val TAG = "TrackExerciseService"
        val INTENT_COMMAND_KEY = "command"
        val INTENT_COMMAND_START_EXERCISE = 1
        val INTENT_COMMAND_STOP_EXERCISE = 0
    }
}

fun startTrackingExercise(context: Context) {
    if (!EXERCISE_LOGGING_ENABLED) return
    context.startService(
        Intent(context, TrackExerciseService::class.java).putExtra(
            TrackExerciseService.INTENT_COMMAND_KEY,
            TrackExerciseService.INTENT_COMMAND_START_EXERCISE
        )
    )
}

fun stopTrackingExercise(context: Context) {
    if (!EXERCISE_LOGGING_ENABLED) return
    context.startService(
        Intent(context, TrackExerciseService::class.java).putExtra(
            TrackExerciseService.INTENT_COMMAND_KEY,
            TrackExerciseService.INTENT_COMMAND_STOP_EXERCISE
        )
    )
}