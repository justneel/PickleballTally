// SPDX-FileCopyrightText: 2025 Neel B Parekh
// SPDX-License-Identifier: GPL-3.0-or-later

package com.justneel.pickleballtally

import androidx.datastore.core.CorruptionException
import com.justneel.pickleballtally.proto.Input
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayOutputStream

class SettingsSerializerTest {
    @Test
    fun `settings survive a write and a read`() = runBlocking {
        val settings = DEFAULT_SETTINGS.toBuilder().setShowTime(false).clearUndoInput().build()
        val output = ByteArrayOutputStream()

        SettingsSerializer.writeTo(settings, output)

        assertEquals(settings, SettingsSerializer.readFrom(output.toByteArray().inputStream()))
    }

    @Test
    fun `unreadable data is reported as corruption`() {
        assertThrows(CorruptionException::class.java) {
            runBlocking { SettingsSerializer.readFrom(byteArrayOf(-1, -1, -1).inputStream()) }
        }
    }

    @Test
    fun `each default gesture controls only one action`() {
        val inputs: List<Input> = with(DEFAULT_SETTINGS) {
            resetGameInputList + oppositeScoreInputList + localScoreInputList + undoInputList
        }
        assertEquals(inputs.distinct(), inputs)
    }
}
