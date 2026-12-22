// SPDX-FileCopyrightText: 2025 Neel B Parekh
// SPDX-License-Identifier: GPL-3.0-or-later

package com.justneel.pickleballtally.service

import com.justneel.pickleballtally.HeartRateModel

/**
 * Exercise logging is disabled because it never worked: [TrackExerciseService] starts a Health
 * Services exercise, but nothing writes the session to Health Connect. A watch app can't write it
 * directly either: HealthConnectClient.getSdkStatus() returns SDK_UNAVAILABLE on Wear OS (checked
 * with connect-client 1.1.0 on an API 35 emulator). Logging needs a companion app on the phone.
 *
 * While this is false, the service is never started or bound, the setting is hidden, and heart rate
 * comes from [HeartRateModel] directly. Before turning it back on, write
 * that companion app, and restore the permissions and
 * foreground service type that the service needs in AndroidManifest.xml.
 */
const val EXERCISE_LOGGING_ENABLED = false
