package com.neonbooster.x

import com.neonbooster.x.core.Formatters
import com.neonbooster.x.core.Status
import com.neonbooster.x.core.StatusRules
import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersAndStatusTest {
    @Test fun bytesAreHumanReadable() {
        assertEquals("512 B", Formatters.bytes(512))
        assertEquals("1.5 KB", Formatters.bytes(1536))
        assertEquals("1.0 GB", Formatters.bytes(1_073_741_824L))
        assertEquals("—", Formatters.bytes(-1))
    }

    @Test fun durationFormats() {
        assertEquals("01:05", Formatters.duration(65_000))
        assertEquals("1:02:05", Formatters.duration(3_725_000))
        assertEquals("00:00", Formatters.duration(-5))
    }

    @Test fun ramThresholds() {
        assertEquals(Status.UNAVAILABLE, StatusRules.ram(null))
        assertEquals(Status.NORMAL, StatusRules.ram(84.9f))
        assertEquals(Status.WARNING, StatusRules.ram(85f))
    }

    @Test fun storageBatteryTemperatureThermal() {
        assertEquals(Status.WARNING, StatusRules.storage(9.9f))
        assertEquals(Status.NORMAL, StatusRules.storage(10f))
        assertEquals(Status.WARNING, StatusRules.battery(15, false))
        assertEquals(Status.NORMAL, StatusRules.battery(15, true))
        assertEquals(Status.UNAVAILABLE, StatusRules.battery(null, false))
        assertEquals(Status.WARNING, StatusRules.temperature(40f))
        assertEquals(Status.NORMAL, StatusRules.temperature(39.9f))
        assertEquals(Status.NORMAL, StatusRules.thermal(1))
        assertEquals(Status.WARNING, StatusRules.thermal(2))
        assertEquals(Status.UNAVAILABLE, StatusRules.thermal(null))
    }

    @Test fun fpsIsComparedToDisplayRefresh() {
        assertEquals(Status.WARNING, StatusRules.fps(40f, 60f))
        assertEquals(Status.NORMAL, StatusRules.fps(55f, 60f))
        assertEquals(Status.UNAVAILABLE, StatusRules.fps(null, 60f))
    }
}
