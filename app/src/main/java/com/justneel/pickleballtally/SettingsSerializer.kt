// SPDX-FileCopyrightText: 2025 Neel B Parekh
// SPDX-License-Identifier: GPL-3.0-or-later

package com.justneel.pickleballtally

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import androidx.health.services.client.data.DataType
import androidx.health.services.client.data.ExerciseType
import com.google.protobuf.InvalidProtocolBufferException
import com.justneel.pickleballtally.proto.Input
import com.justneel.pickleballtally.proto.TallySettings
import java.io.InputStream
import java.io.OutputStream

object SettingsSerializer : Serializer<TallySettings> {
    override val defaultValue: TallySettings = DEFAULT_SETTINGS

    override suspend fun readFrom(input: InputStream): TallySettings {
        try {
            return TallySettings.parseFrom(input)
        } catch (exception: InvalidProtocolBufferException) {
            throw CorruptionException("Cannot read proto.", exception)
        }
    }

    override suspend fun writeTo(
        t: TallySettings,
        output: OutputStream
    ) = t.writeTo(output)
}

val DEFAULT_SETTINGS = TallySettings.newBuilder()
    .apply {
        addAllLocalScoreInput(listOf(Input.SINGLE_TAP_BOTTOM, Input.SWIPE_FROM_BOTTOM))
        addAllOppositeScoreInput(listOf(Input.SINGLE_TAP_TOP, Input.SWIPE_FROM_TOP))
        addAllUndoInput(listOf(Input.SWIPE_FROM_LEFT, Input.SWIPE_FROM_RIGHT))
        addAllResetGameInput(listOf(Input.LONG_PRESS_SCREEN))

        showTime = true
        vibrateOnInput = true
        showHeartRate = true
        logExercise = true
        exerciseType = ExerciseType.TENNIS.id

    }.build()