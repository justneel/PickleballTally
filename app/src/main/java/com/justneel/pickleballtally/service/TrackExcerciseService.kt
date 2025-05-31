package com.justneel.pickleballtally.service

import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import android.util.Log
import androidx.health.services.client.ExerciseUpdateCallback
import androidx.health.services.client.HealthServices
import androidx.health.services.client.data.Availability
import androidx.health.services.client.data.DataType
import androidx.health.services.client.data.ExerciseConfig
import androidx.health.services.client.data.ExerciseLapSummary
import androidx.health.services.client.data.ExerciseType
import androidx.health.services.client.data.ExerciseType.Companion.TENNIS
import androidx.health.services.client.data.ExerciseUpdate
import androidx.health.services.client.endExercise
import androidx.health.services.client.getCurrentExerciseInfo
import androidx.health.services.client.startExercise
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class TrackExcerciseService : Service() {
    enum class ExerciseStatus {
        UNKNOWN,
        OTHER_APP_RUNNING,
        IN_PROGRESS,
        NONE,
    }

    var exerciseStatus: ExerciseStatus = ExerciseStatus.UNKNOWN
        private set

    private val job = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.IO + job)
    private val binder = LocalBinder()

    val healthClient = HealthServices.getClient(this /*context*/)
    val exerciseClient = healthClient.exerciseClient


    val callback = object : ExerciseUpdateCallback {
        override fun onExerciseUpdateReceived(update: ExerciseUpdate) {
            update.exerciseStateInfo.state
//            val exerciseStateInfo = update.exerciseStateInfo
//            val activeDuration = update.activeDurationCheckpoint
//            val latestMetrics = update.latestMetrics
//            val latestGoals = update.latestAchievedGoals
        }

        override fun onLapSummaryReceived(lapSummary: ExerciseLapSummary) {
            // For ExerciseTypes that support laps, this is called when a lap is marked.
        }

        override fun onRegistered() {
            Log.d(TAG, "Registered ExerciseUpdateCallback")
        }

        override fun onRegistrationFailed(throwable: Throwable) {
            Log.e(TAG, "Failed to register ExerciseUpdateCallback", throwable)
        }

        override fun onAvailabilityChanged(
            dataType: DataType<*, *>,
            availability: Availability
        ) {
            // Called when the availability of a particular DataType changes.
//            when {
//                availability is LocationAvailability -> // Relates to Location/GPS.
//                    availability is DataTypeAvailability -> // Relates to another DataType.
//            }
        }
    }
    override fun onCreate() {
        super.onCreate()

        exerciseClient.setUpdateCallback(callback)
    }

    override fun onDestroy() {
        super.onDestroy()
        job.cancel()
    }
    override fun onBind(intent: Intent?): IBinder? {
        return binder
    }

    fun exerciseStatus() {
        scope.launch {

            val exerciseInfo = exerciseClient.getCurrentExerciseInfo()
            when (exerciseInfo.exerciseTrackedStatus) {
//                OTHER_APP_IN_PROGRESS -> // Warn user before continuing, will stop the existing workout.
//                OWNED_EXERCISE_IN_PROGRESS -> // This app has an existing workout.
//                NO_EXERCISE_IN_PROGRESS -> // Start a fresh workout.
            }
        }
    }

    fun startTrackingExercise() {
        Log.d(TAG, "Starting exercise")

        scope.launch {
            val config = ExerciseConfig(
                exerciseType = TENNIS,
                dataTypes = setOf(DataType.HEART_RATE_BPM),
                isAutoPauseAndResumeEnabled = false,
                isGpsEnabled = true,
            )
            exerciseClient.startExercise(config)
        }

    }

    fun endExercise() {
        Log.d(TAG, "Stopping exercise")

        scope.launch {
            exerciseClient.endExercise()
        }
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

    inner class LocalBinder : Binder() {
        fun getService(): TrackExcerciseService = this@TrackExcerciseService
    }
    companion object {
        private val TAG = "TrackExerciseService"
        val INTENT_EXTRA_START_EXERCISE = "startTracking"
    }
}

//fun supports