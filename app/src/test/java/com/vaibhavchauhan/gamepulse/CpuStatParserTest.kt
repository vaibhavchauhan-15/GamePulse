package com.vaibhavchauhan.gamepulse

import com.vaibhavchauhan.gamepulse.monitor.CpuStatParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CpuStatParserTest {
    @Test
    fun parseCpuTimes_returnsExpectedValues() {
        val result = CpuStatParser.parseCpuTimes("cpu  100 200 300 400 50 0 0 0")

        requireNotNull(result)
        assertEquals(1050L, result.total)
        assertEquals(450L, result.idle)
    }

    @Test
    fun parseCpuTimes_returnsNullForInvalidPrefix() {
        val result = CpuStatParser.parseCpuTimes("intr 12 34 56")

        assertNull(result)
    }
}

