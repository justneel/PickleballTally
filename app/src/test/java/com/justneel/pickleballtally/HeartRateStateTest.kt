// SPDX-FileCopyrightText: 2025 Neel B Parekh
// SPDX-License-Identifier: GPL-3.0-or-later

package com.justneel.pickleballtally

import org.junit.Assert.assertEquals
import org.junit.Test

class HeartRateStateTest {
    private fun zoneAt(heartRate: Int) = HeartRateState(currentHeartRate = heartRate).getActiveZone()

    @Test
    fun `zones cover every heart rate without gaps or overlaps`() {
        val zones = HeartRateState().zones

        assertEquals(HeartRateState.NUM_ZONES, zones.size)
        assertEquals((0..220).toList(), zones.flatMap { it.toList() })
    }

    @Test
    fun `zone changes at each boundary for a maximum of 180`() {
        assertEquals(listOf(0, 0, 1, 1, 2, 2, 3), listOf(0, 126, 127, 144, 145, 158, 159).map(::zoneAt))
    }

    @Test
    fun `zones move down as age goes up`() {
        assertEquals(1, HeartRateState(currentHeartRate = 130, age = 40).getActiveZone())
        assertEquals(3, HeartRateState(currentHeartRate = 145, age = 60).getActiveZone())
    }
}
