package com.justneel.pickleballtally

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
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
import com.justneel.pickleballtally.proto.TallySettings
import com.justneel.pickleballtally.service.TrackExerciseConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HeartRateState(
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

@HiltViewModel
class HeartRateModel @Inject constructor(
    @ApplicationContext private val context: Context,
    settingsStore: DataStore<TallySettings>,
) : ViewModel() {
    enum class HeartRateSource {
        UNKNOWN,
        SERVICE,
        CLIENT,
    }

    private var currentHeartRateSource = HeartRateSource.UNKNOWN

    val settings = settingsStore.data
    private val heartStateFlow = MutableStateFlow(HeartRateState())
    val heartRateState = heartStateFlow.asStateFlow()

    var heartRateFromServiceScope: CoroutineScope? = null

    val exerciseService = TrackExerciseConnection.create(context)

    val healthServicesClient: HealthServicesClient = HealthServices.getClient(context)
    val passiveMonitoringClient: PassiveMonitoringClient =
        healthServicesClient.passiveMonitoringClient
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
        viewModelScope.launch {
            settings.collect { settings ->
                if (settings.showHeartRate) {
                    if (settings.logExercise) {
                        useService()
                    } else {
                        useClientDirectly()
                    }
                }
            }
        }

    }

    private fun useService() {
        if (currentHeartRateSource == HeartRateSource.SERVICE) {
            return
        }
        if (currentHeartRateSource == HeartRateSource.CLIENT) {
            passiveMonitoringClient.clearPassiveListenerCallbackAsync()
        }
        currentHeartRateSource = HeartRateSource.SERVICE
        heartRateFromServiceScope =
            CoroutineScope(context = viewModelScope.coroutineContext + SupervisorJob())

        heartRateFromServiceScope?.launch {
            exerciseService.connect()
            exerciseService.serviceFlow.collect { service ->
                heartRateFromServiceScope?.launch {
                    service?.heartRateState?.collect { newHeartRate ->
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
        if (currentHeartRateSource == HeartRateSource.SERVICE) {
            exerciseService.disconnect()
            heartRateFromServiceScope?.cancel()
            heartRateFromServiceScope = null
        }
        currentHeartRateSource = HeartRateSource.CLIENT

        viewModelScope.launch {
            val supportsHeartRate =
                DataType.HEART_RATE_BPM in passiveMonitoringClient.getCapabilities().supportedDataTypesPassiveMonitoring

            if (supportsHeartRate) {
                passiveMonitoringClient.setPassiveListenerCallback(
                    PassiveListenerConfig.builder()
                        .setDataTypes(setOf(DataType.HEART_RATE_BPM))
                        .build(),
                    passiveListenerCallback
                )
            } else {
                Log.e("NEEL", "Does not support heart rate")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        passiveMonitoringClient.clearPassiveListenerCallbackAsync()
    }


    fun onPause() {

    }

    fun onResume() {

    }

    companion object {
        val EXERCISE_TYPE_TO_LOG = ExerciseType.TENNIS
    }
}

