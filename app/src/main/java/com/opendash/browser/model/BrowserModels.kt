package com.opendash.browser.model

import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

const val START_PAGE_URL = "about:opendash"

enum class ThemeMode(val label: String) {
    SYSTEM("Car / System"),
    AUTO_CLOCK("Auto (Clock)"),
    LIGHT("Day (Light)"),
    DARK("Night (Dark)"),
    AMOLED("AMOLED Black")
}

enum class UserAgentProfile(val label: String) {
    ANDROID_CHROME("Android Chrome"),
    DESKTOP_CHROME("Desktop Chrome"),
    DESKTOP_FIREFOX("Desktop Firefox"),
    CUSTOM("Custom")
}

enum class QuickActionPosition(val label: String) {
    TOP("Top bar"),
    BOTTOM("Bottom bar")
}

enum class SearchEngine(val label: String, val queryUrlPrefix: String) {
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q="),
    GOOGLE("Google", "https://www.google.com/search?q="),
    BRAVE("Brave", "https://search.brave.com/search?q=")
}

data class QuickLinkSeed(
    val title: String,
    val url: String,
    val accentHex: String
)

object DefaultQuickLinks {
    val seeds = listOf(
        QuickLinkSeed("YouTube", "https://www.youtube.com", "#EF4444"),
        QuickLinkSeed("Netflix", "https://www.netflix.com", "#DC2626"),
        QuickLinkSeed("Prime Video", "https://www.primevideo.com", "#0EA5E9"),
        QuickLinkSeed("Twitch", "https://www.twitch.tv", "#9333EA"),
        QuickLinkSeed("Plex", "https://app.plex.tv", "#EAB308"),
        QuickLinkSeed("Jellyfin", "https://demo.jellyfin.org/stable/", "#6366F1")
    )
}

object UrlNormalizer {
    private val hostLikeRegex = Regex(
        """^([a-zA-Z0-9-]+\.)+[a-zA-Z]{2,}(:\d+)?(/.*)?$"""
    )
    private val localhostOrIpRegex = Regex(
        """^(localhost|\d{1,3}(\.\d{1,3}){3})(:\d+)?(/.*)?$""",
        RegexOption.IGNORE_CASE
    )

    fun normalizeInput(
        raw: String,
        searchEngine: SearchEngine = SearchEngine.DUCKDUCKGO
    ): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed == START_PAGE_URL) return START_PAGE_URL

        val lower = trimmed.lowercase()
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return trimmed
        }
        if (lower.startsWith("about:")) {
            return trimmed
        }
        if (!trimmed.contains(' ')) {
            if (localhostOrIpRegex.matches(trimmed)) {
                return "http://$trimmed"
            }
            if (hostLikeRegex.matches(trimmed)) {
                return "https://$trimmed"
            }
        }
        val encoded = URLEncoder.encode(trimmed, StandardCharsets.UTF_8.name())
        return "${searchEngine.queryUrlPrefix}$encoded"
    }

    fun extractHost(url: String?): String? {
        if (url.isNullOrBlank() || url.startsWith("about:")) return null
        return runCatching {
            URI(url).host?.lowercase()?.removePrefix("www.")
        }.getOrNull()
    }

    fun displayHost(url: String): String {
        if (url == START_PAGE_URL) return "Start Page"
        return extractHost(url) ?: url
    }

    fun isSafeWebUrl(url: String): Boolean {
        val lower = url.trim().lowercase()
        return lower.startsWith("http://") || lower.startsWith("https://") || lower == START_PAGE_URL
    }
}
