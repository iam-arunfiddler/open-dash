package com.opendash.browser.data

import android.content.Context
import android.content.SharedPreferences
import com.opendash.browser.audio.EqPreset
import com.opendash.browser.audio.EqSettings
import com.opendash.browser.model.QuickActionPosition
import com.opendash.browser.model.SearchEngine
import com.opendash.browser.model.ThemeMode
import com.opendash.browser.model.UserAgentProfile

data class BrowserSettings(
    val themeMode: ThemeMode = ThemeMode.AMOLED,
    val dayStartHour: Int = 6,
    val nightStartHour: Int = 18,
    val nightThemeIsAmoled: Boolean = true,
    val userAgentProfile: UserAgentProfile = UserAgentProfile.ANDROID_CHROME,
    val customUserAgent: String = "",
    val desktopModeDefault: Boolean = false,
    val widevineL3Enabled: Boolean = true,
    val autoFullscreenVideos: Boolean = true,
    val uiScalePercent: Int = 100,
    val searchEngine: SearchEngine = SearchEngine.DUCKDUCKGO,
    val barPosition: QuickActionPosition = QuickActionPosition.TOP,
    val setupGuideCompleted: Boolean = false,
    val wallpaperUri: String? = null,
    val eqSettings: EqSettings = EqSettings()
)

class PreferencesStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("opendash_settings", Context.MODE_PRIVATE)

    fun load(): BrowserSettings {
        val theme = prefs.getString(KEY_THEME, ThemeMode.AMOLED.name)
            ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.AMOLED
        val uaProfile = prefs.getString(KEY_UA_PROFILE, UserAgentProfile.ANDROID_CHROME.name)
            ?.let { runCatching { UserAgentProfile.valueOf(it) }.getOrNull() }
            ?: UserAgentProfile.ANDROID_CHROME
        val search = prefs.getString(KEY_SEARCH_ENGINE, SearchEngine.DUCKDUCKGO.name)
            ?.let { runCatching { SearchEngine.valueOf(it) }.getOrNull() }
            ?: SearchEngine.DUCKDUCKGO
        val barPos = prefs.getString(KEY_BAR_POSITION, QuickActionPosition.TOP.name)
            ?.let { runCatching { QuickActionPosition.valueOf(it) }.getOrNull() }
            ?: QuickActionPosition.TOP
        val eqBands = (prefs.getString(KEY_EQ_BANDS, null) ?: "0,0,0,0,0")
            .split(",")
            .map { it.trim().toIntOrNull() ?: 0 }
        val eq = EqSettings(
            enabled = prefs.getBoolean(KEY_EQ_ENABLED, false),
            presetName = prefs.getString(KEY_EQ_PRESET, EqPreset.CAR_BASS.label) ?: EqPreset.CAR_BASS.label,
            bandsDb = eqBands,
            bassBoostPercent = prefs.getInt(KEY_EQ_BASS, 0),
            preampDb = prefs.getInt(KEY_EQ_PREAMP, 0)
        ).normalized()

        return BrowserSettings(
            themeMode = theme,
            dayStartHour = prefs.getInt(KEY_DAY_START_HOUR, 6).coerceIn(0, 23),
            nightStartHour = prefs.getInt(KEY_NIGHT_START_HOUR, 18).coerceIn(0, 23),
            nightThemeIsAmoled = prefs.getBoolean(KEY_NIGHT_AMOLED, true),
            userAgentProfile = uaProfile,
            customUserAgent = prefs.getString(KEY_CUSTOM_UA, "") ?: "",
            desktopModeDefault = prefs.getBoolean(KEY_DESKTOP_DEFAULT, false),
            widevineL3Enabled = prefs.getBoolean(KEY_WIDEVINE_L3, true),
            autoFullscreenVideos = prefs.getBoolean(KEY_AUTO_FULLSCREEN, true),
            uiScalePercent = prefs.getInt(KEY_UI_SCALE, 100).coerceIn(75, 160),
            searchEngine = search,
            barPosition = barPos,
            setupGuideCompleted = prefs.getBoolean(KEY_SETUP_DONE, false),
            wallpaperUri = prefs.getString(KEY_WALLPAPER_URI, null),
            eqSettings = eq
        )
    }

    fun save(settings: BrowserSettings) {
        prefs.edit()
            .putString(KEY_THEME, settings.themeMode.name)
            .putInt(KEY_DAY_START_HOUR, settings.dayStartHour.coerceIn(0, 23))
            .putInt(KEY_NIGHT_START_HOUR, settings.nightStartHour.coerceIn(0, 23))
            .putBoolean(KEY_NIGHT_AMOLED, settings.nightThemeIsAmoled)
            .putString(KEY_UA_PROFILE, settings.userAgentProfile.name)
            .putString(KEY_CUSTOM_UA, settings.customUserAgent)
            .putBoolean(KEY_DESKTOP_DEFAULT, settings.desktopModeDefault)
            .putBoolean(KEY_WIDEVINE_L3, settings.widevineL3Enabled)
            .putBoolean(KEY_AUTO_FULLSCREEN, settings.autoFullscreenVideos)
            .putInt(KEY_UI_SCALE, settings.uiScalePercent.coerceIn(75, 160))
            .putString(KEY_SEARCH_ENGINE, settings.searchEngine.name)
            .putString(KEY_BAR_POSITION, settings.barPosition.name)
            .putBoolean(KEY_SETUP_DONE, settings.setupGuideCompleted)
            .putString(KEY_WALLPAPER_URI, settings.wallpaperUri)
            .putBoolean(KEY_EQ_ENABLED, settings.eqSettings.enabled)
            .putString(KEY_EQ_PRESET, settings.eqSettings.presetName)
            .putString(KEY_EQ_BANDS, settings.eqSettings.normalized().bandsDb.joinToString(","))
            .putInt(KEY_EQ_BASS, settings.eqSettings.bassBoostPercent.coerceIn(0, 100))
            .putInt(KEY_EQ_PREAMP, settings.eqSettings.preampDb.coerceIn(0, 6))
            .apply()
    }

    companion object {
        private const val KEY_THEME = "theme_mode"
        private const val KEY_DAY_START_HOUR = "day_start_hour"
        private const val KEY_NIGHT_START_HOUR = "night_start_hour"
        private const val KEY_NIGHT_AMOLED = "night_theme_amoled"
        private const val KEY_UA_PROFILE = "ua_profile"
        private const val KEY_CUSTOM_UA = "custom_ua"
        private const val KEY_DESKTOP_DEFAULT = "desktop_default"
        private const val KEY_WIDEVINE_L3 = "widevine_l3_enabled"
        private const val KEY_AUTO_FULLSCREEN = "auto_fullscreen_videos"
        private const val KEY_UI_SCALE = "ui_scale_percent"
        private const val KEY_SEARCH_ENGINE = "search_engine"
        private const val KEY_BAR_POSITION = "bar_position"
        private const val KEY_SETUP_DONE = "setup_guide_completed"
        private const val KEY_WALLPAPER_URI = "wallpaper_uri"
        private const val KEY_EQ_ENABLED = "eq_enabled"
        private const val KEY_EQ_PRESET = "eq_preset"
        private const val KEY_EQ_BANDS = "eq_bands_db"
        private const val KEY_EQ_BASS = "eq_bass_percent"
        private const val KEY_EQ_PREAMP = "eq_preamp_db"
    }
}
