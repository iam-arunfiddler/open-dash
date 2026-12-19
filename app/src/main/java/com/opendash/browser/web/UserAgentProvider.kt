package com.opendash.browser.web

import android.webkit.WebView
import androidx.webkit.UserAgentMetadata
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import com.opendash.browser.model.UserAgentProfile

object UserAgentProvider {
    private val chromeVersionRegex = Regex("""Chrome/(\d+\.\d+\.\d+\.\d+)""")
    private const val FALLBACK_CHROME_VERSION = "134.0.0.0"
    private const val FIREFOX_VERSION = "136.0"

    fun extractChromeVersion(defaultWebViewUa: String): String {
        return chromeVersionRegex.find(defaultWebViewUa)?.groupValues?.get(1)
            ?: FALLBACK_CHROME_VERSION
    }

    fun mobileChromeUa(chromeVersion: String): String =
        "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$chromeVersion Mobile Safari/537.36"

    fun desktopChromeUa(chromeVersion: String): String =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$chromeVersion Safari/537.36"

    fun mobileFirefoxUa(): String =
        "Mozilla/5.0 (Android 10; Mobile; rv:$FIREFOX_VERSION) Gecko/$FIREFOX_VERSION Firefox/$FIREFOX_VERSION"

    fun desktopFirefoxUa(): String =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:$FIREFOX_VERSION) Gecko/20100101 Firefox/$FIREFOX_VERSION"

    fun resolve(
        defaultMobileUa: String,
        profile: UserAgentProfile,
        desktopModeOverride: Boolean,
        customUserAgent: String
    ): String {
        val chromeVersion = extractChromeVersion(defaultMobileUa)
        return when (profile) {
            UserAgentProfile.ANDROID_CHROME ->
                if (desktopModeOverride) desktopChromeUa(chromeVersion) else mobileChromeUa(chromeVersion)
            UserAgentProfile.DESKTOP_CHROME -> desktopChromeUa(chromeVersion)
            UserAgentProfile.DESKTOP_FIREFOX -> desktopFirefoxUa()
            UserAgentProfile.CUSTOM ->
                customUserAgent.takeIf { it.isNotBlank() }
                    ?: if (desktopModeOverride) desktopChromeUa(chromeVersion) else mobileChromeUa(chromeVersion)
        }
    }

    fun applyUserAgentMetadata(
        webView: WebView,
        defaultMobileUa: String,
        profile: UserAgentProfile,
        desktopModeOverride: Boolean,
        resolvedUa: String
    ) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.USER_AGENT_METADATA)) return
        val chromeVersion = extractChromeVersion(defaultMobileUa)
        val major = chromeVersion.substringBefore('.')
        val isDesktop = desktopModeOverride ||
            profile == UserAgentProfile.DESKTOP_CHROME ||
            profile == UserAgentProfile.DESKTOP_FIREFOX

        val metadata = when (profile) {
            UserAgentProfile.ANDROID_CHROME,
            UserAgentProfile.DESKTOP_CHROME -> UserAgentMetadata.Builder()
                .setBrandVersionList(
                    listOf(
                        UserAgentMetadata.BrandVersion.Builder()
                            .setBrand("Google Chrome")
                            .setMajorVersion(major)
                            .setFullVersion(chromeVersion)
                            .build(),
                        UserAgentMetadata.BrandVersion.Builder()
                            .setBrand("Chromium")
                            .setMajorVersion(major)
                            .setFullVersion(chromeVersion)
                            .build()
                    )
                )
                .setFullVersion(chromeVersion)
                .setPlatform(if (isDesktop) "Windows" else "Android")
                .setPlatformVersion("10.0.0")
                .setArchitecture(if (isDesktop) "x86" else "")
                .setModel("")
                .setMobile(!isDesktop)
                .setBitness(if (isDesktop) 64 else UserAgentMetadata.BITNESS_DEFAULT)
                .setWow64(false)
                .build()

            UserAgentProfile.DESKTOP_FIREFOX -> UserAgentMetadata.Builder()
                .setPlatform("Windows")
                .setPlatformVersion("10.0.0")
                .setArchitecture("x86")
                .setModel("")
                .setMobile(false)
                .setBitness(64)
                .setWow64(false)
                .build()

            UserAgentProfile.CUSTOM -> UserAgentMetadata.Builder()
                .setMobile(resolvedUa.contains("Mobile"))
                .build()
        }

        WebSettingsCompat.setUserAgentMetadata(webView.settings, metadata)
    }
}
