package com.opendash.browser

import com.opendash.browser.model.UserAgentProfile
import com.opendash.browser.web.UserAgentProvider
import org.junit.Assert.assertEquals
import org.junit.Test

class UserAgentProviderTest {
    private val mobileUa =
        "Mozilla/5.0 (Linux; Android 15; Pixel 9; wv) AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/159.0.8154.107 Mobile Safari/537.36"

    @Test
    fun extractsRealChromeVersionFromWebViewUa() {
        assertEquals("159.0.8154.107", UserAgentProvider.extractChromeVersion(mobileUa))
    }

    @Test
    fun desktopOverrideUsesMatchingDesktopChromeUa() {
        assertEquals(
            UserAgentProvider.desktopChromeUa("159.0.8154.107"),
            UserAgentProvider.resolve(mobileUa, UserAgentProfile.ANDROID_CHROME, true, "")
        )
    }

    @Test
    fun androidProfileStripsWvTokenAndKeepsRealVersion() {
        assertEquals(
            UserAgentProvider.mobileChromeUa("159.0.8154.107"),
            UserAgentProvider.resolve(mobileUa, UserAgentProfile.ANDROID_CHROME, false, "")
        )
    }

    @Test
    fun customProfileFallsBackToMatchingMobileUaWhenBlank() {
        assertEquals(
            UserAgentProvider.mobileChromeUa("159.0.8154.107"),
            UserAgentProvider.resolve(mobileUa, UserAgentProfile.CUSTOM, false, "   ")
        )
    }

    @Test
    fun customProfileUsesProvidedString() {
        val custom = "CustomDash/1.0"
        assertEquals(
            custom,
            UserAgentProvider.resolve(mobileUa, UserAgentProfile.CUSTOM, false, custom)
        )
    }
}
