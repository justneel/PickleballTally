package com.justneel.pickleballtally

import android.content.Context
import android.util.Log
import androidx.health.services.client.HealthServices
import androidx.health.services.client.PassiveListenerCallback
import androidx.health.services.client.PassiveMonitoringClient
import androidx.health.services.client.data.DataPointContainer
import androidx.health.services.client.data.DataType
import androidx.health.services.client.data.HealthEvent
import androidx.health.services.client.data.HeartRateAccuracy
import androidx.health.services.client.data.HeartRateAccuracy.SensorStatus.Companion.ACCURACY_HIGH
import androidx.health.services.client.data.HeartRateAccuracy.SensorStatus.Companion.ACCURACY_MEDIUM
import androidx.health.services.client.data.PassiveListenerConfig
import androidx.health.services.client.data.UserActivityInfo
import androidx.health.services.client.getCapabilities
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HeartState(
    val currentHeartRate: Int = 60,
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

    fun zoneActive(num: Int): Boolean {
        return currentHeartRate >= zones[num].first && currentHeartRate <= zones[num].last
    }

    fun getActiveZone() : Int {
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
class HeartRateModel @Inject constructor(@ApplicationContext private val context: Context) :
    ViewModel() {
    var supportsHeartRate: Boolean = false
        private set

    private val uiStateFlow = MutableStateFlow(HeartState())
    val heartRateState: StateFlow<HeartState> = uiStateFlow.asStateFlow()

    val passiveMonitoringClient: PassiveMonitoringClient
    val passiveListenerCallback: PassiveListenerCallback = object : PassiveListenerCallback {
        override fun onHealthEventReceived(event: HealthEvent) {
            Log.e("NEEL", "onHealthEventRecevied: $event")
        }

        override fun onPermissionLost() {
            Log.e("NEEL", "onPermissionLost")
        }

        override fun onRegistered() {
            Log.e("NEEL", "onRegistered")
        }

        override fun onRegistrationFailed(throwable: Throwable) {
            Log.e("NEEL", "onRegistrationFailed", throwable)
        }

        override fun onUserActivityInfoReceived(info: UserActivityInfo) {
            Log.e("NEEL","onUserActivityInfoReceived: $info")
        }

        override fun onNewDataPointsReceived(dataPoints: DataPointContainer) {
            Log.e("NEEL", "onNewDataPoints: $dataPoints")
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
                // HEART_RATE_BPM is a SAMPLE type, so start and end times are the same.
                .maxByOrNull { it.timeDurationFromBoot }?.value ?: -1.0
            Log.e("NEEL", "new heartRate: $heartRate")
            uiStateFlow.update { state -> state.copy(currentHeartRate = heartRate.toInt()) }
        }
    }

    init {
        passiveMonitoringClient = HealthServices.getClient(context).passiveMonitoringClient
    }

    fun registerListener() {
        viewModelScope.launch {
            val capabilities = passiveMonitoringClient.getCapabilities()
            supportsHeartRate =
                DataType.HEART_RATE_BPM in capabilities.supportedDataTypesPassiveMonitoring

            if (supportsHeartRate) {
                Log.e("NEEL", "registering heart rate callback")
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

//    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
//    fun getRestingHeartRate() {
//        viewModelScope.launch {
//            val PERMISSIONS = listOf(HealthPermission.getReadPermission(RestingHeartRateRecord::class))
//            val requestPermissionActivityContract = PermissionController.createRequestPermissionResultContract()
//
//            val requestPermissions = registerForActivityResult(requestPermissionActivityContract) { granted ->
//                if (granted.containsAll(PERMISSIONS)) {
//                    // Permissions successfully granted
//                } else {
//                    // Lack of required permissions
//                }
//            }
//
//            suspend fun checkPermissionsAndRun(healthConnectClient: HealthConnectClient) {
//                val granted = healthConnectClient.permissionController.getGrantedPermissions()
//                if (granted.containsAll(PERMISSIONS)) {
//                    // Permissions already granted; proceed with inserting or reading data
//                } else {
//                    requestPermissions.launch(PERMISSIONS)
//                }
//            }
//        }
//    }

    override fun onCleared() {
        super.onCleared()
        passiveMonitoringClient.clearPassiveListenerCallbackAsync()
    }
}

