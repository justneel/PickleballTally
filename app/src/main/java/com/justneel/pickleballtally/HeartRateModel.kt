// SPDX-FileCopyrightText: 2025 Neel B Parekh
// SPDX-License-Identifier: GPL-3.0-or-later

package com.justneel.pickleballtally

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.health.connect.HealthPermissions
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.datastore.core.DataStore
import androidx.health.services.client.ExerciseClient
import androidx.health.services.client.HealthServices
import androidx.health.services.client.HealthServicesClient
import androidx.health.services.client.HealthServicesException
import androidx.health.services.client.MeasureCallback
import androidx.health.services.client.data.Availability
import androidx.health.services.client.data.DataPointContainer
import androidx.health.services.client.data.DataType
import androidx.health.services.client.data.ExerciseType
import androidx.health.services.client.data.HeartRateAccuracy
import androidx.health.services.client.data.HeartRateAccuracy.SensorStatus.Companion.ACCURACY_HIGH
import androidx.health.services.client.data.HeartRateAccuracy.SensorStatus.Companion.ACCURACY_MEDIUM
import androidx.health.services.client.data.DeltaDataType
import androidx.health.services.client.getCapabilities
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.justneel.pickleballtally.proto.TallySettings
import com.justneel.pickleballtally.service.EXERCISE_LOGGING_ENABLED
import com.justneel.pickleballtally.service.TrackExerciseConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HeartRateState(
    val currentHeartRate: Int = 0,
    val restingHeartRate: Int = 60,
    val age: Int = 40,
) {
    val heartRateMax = 220 - age
    val zones: List<IntRange> = buildList {
        val z1HighHR = (heartRateMax * 0.7f).toInt()
        val z2HighHR = (heartRateMax * 0.8f).toInt()
        val z3HighHR = (heartRateMax * 0.88f).toInt()

        add(IntRange(0, z1HighHR))
        add(IntRange(z1HighHR + 1, z2HighHR))
        add(IntRange(z2HighHR + 1, z3HighHR))
        add(IntRange(z3HighHR + 1, 220))
    }

    init {
        assert(zones.size == NUM_ZONES)
    }

    fun getActiveZone(): Int {
        zones.forEachIndexed { index, zone ->
            if (zone.contains(currentHeartRate)) {
                return index
            }
        }
        return 0
    }

    companion object {
        val NUM_ZONES = 4
    }
}

/** Wear OS 6 (API 36) replaced BODY_SENSORS with a permission specific to heart rate. */
val HEART_RATE_PERMISSION: String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
        HealthPermissions.READ_HEART_RATE
    } else {
        Manifest.permission.BODY_SENSORS
    }

fun hasHeartRatePermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, HEART_RATE_PERMISSION) ==
            PackageManager.PERMISSION_GRANTED

@HiltViewModel
class HeartRateModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    settingsStore: DataStore<TallySettings>,
) : ViewModel() {
    enum class HeartRateSource {
        NONE,
        SERVICE,
        CLIENT,
    }

    private var currentHeartRateSource = HeartRateSource.NONE

    val settings = settingsStore.data
    private val heartStateFlow = MutableStateFlow(HeartRateState())
    val heartRateState = heartStateFlow.asStateFlow()

    var heartRateFromServiceScope: CoroutineScope? = null

    val exerciseService = TrackExerciseConnection.create(context)

    val healthServicesClient: HealthServicesClient = HealthServices.getClient(context)

    // MeasureClient delivers readings about once a second, for as long as the callback is registered.
    // PassiveMonitoringClient batches them for background use, which leaves the display stale.
    private val measureClient = healthServicesClient.measureClient
    private val measureCallback = object : MeasureCallback {
        override fun onRegistrationFailed(throwable: Throwable) {
            Log.e(TAG, "Failed to register for heart rate updates", throwable)
        }

        override fun onAvailabilityChanged(dataType: DeltaDataType<*, *>, availability: Availability) {}

        override fun onDataReceived(data: DataPointContainer) {
            val heartRate = data.getData(DataType.HEART_RATE_BPM)
                .filter { it.dataType == DataType.HEART_RATE_BPM }
                .filter {
                    it.accuracy == null ||
                            setOf(
                                ACCURACY_HIGH,
                                ACCURACY_MEDIUM
                            ).contains((it.accuracy as HeartRateAccuracy).sensorStatus)
                }
                .filter {
                    it.value > 0
                }
                .maxByOrNull { it.timeDurationFromBoot }?.value ?: 0
            heartRate.toInt().let { it ->
                if (it > 0) {
                    heartStateFlow.update { state -> state.copy(currentHeartRate = heartRate.toInt()) }
                }
            }

        }
    }

    private val hasPermission = MutableStateFlow(hasHeartRatePermission(context))
    private val isResumed = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            combine(settings, hasPermission, isResumed) { settings, hasPermission, isResumed ->
                when {
                    !settings.showHeartRate || !hasPermission || !isResumed -> HeartRateSource.NONE
                    EXERCISE_LOGGING_ENABLED && settings.logExercise -> HeartRateSource.SERVICE
                    else -> HeartRateSource.CLIENT
                }
            }.collect { source ->
                when (source) {
                    HeartRateSource.NONE -> stopListening()
                    HeartRateSource.SERVICE -> useService()
                    HeartRateSource.CLIENT -> useClientDirectly()
                }
            }
        }
    }

    private fun stopListening() {
        when (currentHeartRateSource) {
            HeartRateSource.CLIENT -> measureClient.unregisterMeasureCallbackAsync(DataType.HEART_RATE_BPM, measureCallback)
            HeartRateSource.SERVICE -> {
                exerciseService.disconnect()
                heartRateFromServiceScope?.cancel()
                heartRateFromServiceScope = null
            }
            HeartRateSource.NONE -> {}
        }
        currentHeartRateSource = HeartRateSource.NONE
    }

    private fun useService() {
        if (currentHeartRateSource == HeartRateSource.SERVICE) {
            return
        }
        stopListening()
        currentHeartRateSource = HeartRateSource.SERVICE
        heartRateFromServiceScope =
            CoroutineScope(context = viewModelScope.coroutineContext + SupervisorJob())

        Log.d(TAG, "registering to listen to heart rate through service")
        heartRateFromServiceScope?.launch {
            exerciseService.connect()
            exerciseService.serviceFlow.collect { service ->
                heartRateFromServiceScope?.launch {
                    service?.heartRateState?.collect { newHeartRate ->
//                        Log.d(TAG, "latest heart rate: $newHeartRate")
                        heartStateFlow.update { it.copy(currentHeartRate = newHeartRate.toInt()) }
                    }
                }
            }
        }
    }

    private fun useClientDirectly() {
        if (currentHeartRateSource == HeartRateSource.CLIENT) {
            return
        }
        stopListening()
        currentHeartRateSource = HeartRateSource.CLIENT

        viewModelScope.launch {
            val supportsHeartRate = try {
                DataType.HEART_RATE_BPM in measureClient.getCapabilities().supportedDataTypesMeasure
            } catch (e: HealthServicesException) {
                Log.e(TAG, "Could not read Health Services capabilities", e)
                false
            }
            if (currentHeartRateSource != HeartRateSource.CLIENT) {
                return@launch
            }

            if (supportsHeartRate) {
                measureClient.registerMeasureCallback(DataType.HEART_RATE_BPM, measureCallback)
            } else {
                Log.w(TAG, "Does not support heart rate")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopListening()
    }

    /** Picks up a permission that the user granted or revoked while the activity was paused. */
    fun onResume() {
        hasPermission.value = hasHeartRatePermission(context)
        isResumed.value = true
    }

    /** Turns the sensor off while the score isn't on screen. */
    fun onPause() {
        isResumed.value = false
    }

    companion object {
        private val TAG = "HeartRateModel"
        val EXERCISE_TYPE_TO_LOG = ExerciseType.TENNIS
    }
}

