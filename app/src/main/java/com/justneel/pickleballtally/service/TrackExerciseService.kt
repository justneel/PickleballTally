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
import androidx.health.services.client.data.ExerciseType.Companion.TENNIS
import androidx.health.services.client.data.ExerciseUpdate
import androidx.health.services.client.endExercise
import androidx.health.services.client.startExercise
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@AndroidEntryPoint
class TrackExerciseService : Service() {

    var exerciseStarted = false
        private set

    private val job = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.IO + job)
    private val binder = LocalBinder()

    lateinit var healthClient : HealthServicesClient
    lateinit var exerciseClient : ExerciseClient


    val callback = object : ExerciseUpdateCallback {
        override fun onExerciseUpdateReceived(update: ExerciseUpdate) {
            Log.d(TAG, "onExerciseUpdate: $update")
//            val exerciseStateInfo = update.exerciseStateInfo
//            val activeDuration = update.activeDurationCheckpoint
//            val latestMetrics = update.latestMetrics
//            val latestGoals = update.latestAchievedGoals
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

    fun startTrackingExercise() {
        Log.d(TAG, "Starting exercise")

        if (exerciseStarted) {
            Log.d(TAG, "Exercise already started, not restarting")
            return
        }
        scope.launch {
            val config = ExerciseConfig(
                exerciseType = TENNIS,
                dataTypes = setOf(DataType.HEART_RATE_BPM),
//                dataTypes = emptySet<DataType<*, *>>(),
                isAutoPauseAndResumeEnabled = false,
                isGpsEnabled = false,
            )
            exerciseClient.startExercise(config)
            exerciseStarted = true
            Log.d(TAG, "Exercise started")
        }
    }

    fun endExercise() {
        Log.d(TAG, "Stopping exercise")

        if (exerciseStarted) {
            scope.launch {
                exerciseClient.endExercise()
                exerciseStarted = false
                stopSelf()
            }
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
    context.startService(
        Intent(context, TrackExerciseService::class.java).putExtra(
            TrackExerciseService.INTENT_COMMAND_KEY,
            TrackExerciseService.INTENT_COMMAND_START_EXERCISE
        )
    )
}

fun stopTrackingExercise(context: Context) {
    context.startService(
        Intent(context, TrackExerciseService::class.java).putExtra(
            TrackExerciseService.INTENT_COMMAND_KEY,
            TrackExerciseService.INTENT_COMMAND_STOP_EXERCISE
        )
    )
}