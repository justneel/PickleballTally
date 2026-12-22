// SPDX-FileCopyrightText: 2025 Neel B Parekh
// SPDX-License-Identifier: GPL-3.0-or-later

package com.justneel.pickleballtally.service

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

class TrackExerciseConnection private constructor(val context: Context) : ServiceConnection {
    var boundToService: Boolean = false
        private set

    private val serviceMutableFlow = MutableStateFlow<TrackExerciseService?>(null)
    val serviceFlow : StateFlow<TrackExerciseService?> = serviceMutableFlow

    override fun onServiceConnected(componentName: ComponentName?, binder: IBinder?) {
        Log.d(TAG, "service connected")
        val binder = binder as TrackExerciseService.LocalBinder
        serviceMutableFlow.update { binder.getService() }
    }

    override fun onServiceDisconnected(componentName: ComponentName?) {
        Log.d(TAG, "service disconnected")
        serviceMutableFlow.update { null }
    }

    fun connect() {
        if (!EXERCISE_LOGGING_ENABLED) return
        Log.d(TAG, "attempting to connect to service")
        boundToService = true
        context.bindService(Intent(context, TrackExerciseService::class.java), this, Context.BIND_AUTO_CREATE)
    }

    fun disconnect() {
        if (!boundToService) return
        Log.d(TAG, "disconnecting from service")
        boundToService = false
        context.unbindService(this)
    }

    companion object {
        private val TAG = "ExerciseConnection"

        fun create(context: Context) = TrackExerciseConnection(context)

        fun connect(context: Context) : TrackExerciseConnection {
            return create(context).apply {
                connect()
            }
        }
    }
}