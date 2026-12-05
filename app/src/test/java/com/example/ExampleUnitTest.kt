package com.example

import com.example.data.local.CloneMode
import com.example.data.local.TwinTypeConverters
import com.example.twin.WebClonePresets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `web presets resolve matching social apps`() {
        assertEquals(
            "https://web.whatsapp.com",
            WebClonePresets.findMatchingUrl("com.whatsapp", "WhatsApp")
        )
        assertEquals(
            "https://www.instagram.com",
            WebClonePresets.findMatchingUrl("com.instagram.android", "Instagram")
        )
        assertNull(WebClonePresets.findMatchingUrl("com.android.calculator2", "Calculator"))
    }

    @Test
    fun `twin type converters roundtrip clone mode safely`() {
        val converters = TwinTypeConverters()
        assertEquals("WORK_PROFILE", converters.fromCloneMode(CloneMode.WORK_PROFILE))
        assertEquals(CloneMode.WORK_PROFILE, converters.toCloneMode("WORK_PROFILE"))
        assertEquals(CloneMode.WEB_SANDBOX, converters.toCloneMode("UNKNOWN_VALUE"))
    }

    @Test
    fun `presets contain valid https urls`() {
        assertTrue(WebClonePresets.presets.isNotEmpty())
        assertTrue(WebClonePresets.presets.all { it.url.startsWith("https://") })
    }
}
