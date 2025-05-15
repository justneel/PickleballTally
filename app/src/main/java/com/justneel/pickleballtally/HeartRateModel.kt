package com.justneel.pickleballtally

import android.content.Context
import android.util.Log
import androidx.health.services.client.ExerciseClient
import androidx.health.services.client.HealthServices
import androidx.health.services.client.HealthServicesClient
import androidx.health.services.client.PassiveListenerCallback
import androidx.health.services.client.PassiveMonitoringClient
import androidx.health.services.client.data.DataPointContainer
import androidx.health.services.client.data.DataType
import androidx.health.services.client.data.ExerciseType
import androidx.health.services.client.data.HeartRateAccuracy
import androidx.health.services.client.data.HeartRateAccuracy.SensorStatus.Companion.ACCURACY_HIGH
import androidx.health.services.client.data.HeartRateAccuracy.SensorStatus.Companion.ACCURACY_MEDIUM
import androidx.health.services.client.data.PassiveListenerConfig
import androidx.health.services.client.getCapabilities
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HeartRateState(
    val supportsHeartRate: Boolean = false,
    val registeredForEvents: Boolean = false,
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
        if (!registeredForEvents) {
            return -1
        }
        zones.forEachIndexed { index, zone ->
            if (zone.contains(currentHeartRate)) {
                return index
            }
        }
        throw IllegalArgumentException()
    }

    companion object {
        val NUM_ZONES = 4
    }
}

data class ExcerciseTrackingState(
    val hasCapability: Boolean = false,
    val currentlyTracking: Boolean = false,
)

@HiltViewModel
class HeartRateModel @Inject constructor(@ApplicationContext private val context: Context) :
    ViewModel() {

    private val heartStateFlow = MutableStateFlow(HeartRateState())
    val heartRateState = heartStateFlow.asStateFlow()

    private val excerciseTrackingStateFlow = MutableStateFlow(ExcerciseTrackingState())
    val excerciseTrackingState = excerciseTrackingStateFlow.asStateFlow()

    val healthServicesClient: HealthServicesClient
    val exerciseClient: ExerciseClient
    val passiveMonitoringClient: PassiveMonitoringClient
    val passiveListenerCallback: PassiveListenerCallback = object : PassiveListenerCallback {

        override fun onRegistered() {
            heartStateFlow.update { it.copy(registeredForEvents = true) }
        }

        override fun onRegistrationFailed(throwable: Throwable) {
            heartStateFlow.update { it.copy(registeredForEvents = false) }
        }

        override fun onPermissionLost() {
            heartStateFlow.update { it.copy(registeredForEvents = false) }
        }

        override fun onNewDataPointsReceived(dataPoints: DataPointContainer) {
            val heartRate = dataPoints.getData(DataType.HEART_RATE_BPM)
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

    init {
        healthServicesClient = HealthServices.getClient(context)
        exerciseClient = healthServicesClient.exerciseClient
        passiveMonitoringClient = healthServicesClient.passiveMonitoringClient
    }

    fun registerListener() {
        viewModelScope.launch {
            val supportsHeartRate =
                DataType.HEART_RATE_BPM in passiveMonitoringClient.getCapabilities().supportedDataTypesPassiveMonitoring

            heartStateFlow.update { it.copy(supportsHeartRate = supportsHeartRate) }
            if (supportsHeartRate) {
                passiveMonitoringClient.setPassiveListenerCallback(
                    PassiveListenerConfig.builder()
                        .setDataTypes(setOf(DataType.HEART_RATE_BPM, DataType.STEPS))
                        .build(),
                    passiveListenerCallback
                )
            } else {
                Log.e("NEEL", "Does not support heart rate")
            }

            val supportsExercise =  EXERCISE_TYPE_TO_LOG in exerciseClient.getCapabilities().supportedExerciseTypes
            excerciseTrackingStateFlow.update { it.copy(hasCapability = supportsExercise) }

            if (!supportsExercise) {
                Log.e("NEEL", "Device does not support $EXERCISE_TYPE_TO_LOG")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        passiveMonitoringClient.clearPassiveListenerCallbackAsync()
    }

    companion object {
        val EXERCISE_TYPE_TO_LOG = ExerciseType.TENNIS
    }
}

