package com.opendash.browser

import com.opendash.browser.audio.EqPreset
import com.opendash.browser.audio.EqSettings
import com.opendash.browser.web.WebAudioEqScript
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioEqTest {
    @Test
    fun normalizesOutOfRangeValues() {
        val raw = EqSettings(
            enabled = true,
            bandsDb = listOf(-30, 5, 25),
            bassBoostPercent = 180,
            preampDb = 12
        ).normalized()
        assertEquals(listOf(-12, 5, 12, 0, 0), raw.bandsDb)
        assertEquals(100, raw.bassBoostPercent)
        assertEquals(6, raw.preampDb)
    }

    @Test
    fun webAudioEqScriptSkipsDrmHostsAndChecksMediaKeys() {
        val js = WebAudioEqScript.buildInitJs(EqSettings(enabled = true, bandsDb = EqPreset.CAR_BASS.bandsDb))
        assertTrue(js.contains("netflix.com"))
        assertTrue(js.contains("primevideo.com"))
        assertTrue(js.contains("el.mediaKeys"))
    }
}
