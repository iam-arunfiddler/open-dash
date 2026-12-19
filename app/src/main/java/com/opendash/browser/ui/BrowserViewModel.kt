package com.opendash.browser.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.WebView
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.opendash.browser.OpenDashApp
import com.opendash.browser.audio.EqSettings
import com.opendash.browser.data.BrowserSettings
import com.opendash.browser.data.db.BookmarkEntity
import com.opendash.browser.data.db.HistoryEntity
import com.opendash.browser.data.db.QuickLinkEntity
import com.opendash.browser.data.db.SiteOverrideEntity
import com.opendash.browser.data.db.TabEntity
import com.opendash.browser.data.db.VideoProgressEntity
import com.opendash.browser.model.START_PAGE_URL
import com.opendash.browser.model.UrlNormalizer
import com.opendash.browser.web.FaviconCache
import com.opendash.browser.web.WebViewFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BrowserTabState(
    val id: Long,
    val title: String,
    val url: String,
    val desktopMode: Boolean,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false
)

data class ClosedTabRecord(
    val title: String,
    val url: String,
    val desktopMode: Boolean
)

data class ActiveVideoRequest(
    val uri: Uri,
    val title: String,
    val initialPositionMs: Long = 0L
)

data class BrowserUiState(
    val tabs: List<BrowserTabState> = emptyList(),
    val activeTabId: Long? = null,
    val closedTabs: List<ClosedTabRecord> = emptyList(),
    val quickLinks: List<QuickLinkEntity> = emptyList(),
    val bookmarks: List<BookmarkEntity> = emptyList(),
    val history: List<HistoryEntity> = emptyList(),
    val siteOverrides: List<SiteOverrideEntity> = emptyList(),
    val videoProgressMap: Map<String, VideoProgressEntity> = emptyMap(),
    val settings: BrowserSettings = BrowserSettings(),
    val isReady: Boolean = false,
    val showLocalVideos: Boolean = false,
    val activeVideo: ActiveVideoRequest? = null,
    val showTabsSheet: Boolean = false,
    val showLibrarySheet: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val showEqualizerSheet: Boolean = false,
    val showSetupGuide: Boolean = false,
    val toastMessage: String? = null,
    val faviconRevision: Int = 0
) {
    val activeTab: BrowserTabState?
        get() = tabs.firstOrNull { it.id == activeTabId } ?: tabs.firstOrNull()

    val isCurrentBookmarked: Boolean
        get() {
            val url = activeTab?.url ?: return false
            return url != START_PAGE_URL && bookmarks.any { it.url == url }
        }

    val isCurrentPinnedToHome: Boolean
        get() {
            val host = UrlNormalizer.extractHost(activeTab?.url) ?: return false
            return quickLinks.any { UrlNormalizer.extractHost(it.url) == host }
        }
}

class BrowserViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as OpenDashApp
    private val repo = app.repository
    private val prefs = app.preferences

    private val _uiState = MutableStateFlow(BrowserUiState(settings = prefs.load()))
    val uiState: StateFlow<BrowserUiState> = _uiState.asStateFlow()

    private val webViews = mutableMapOf<Long, WebView>()

    init {
        viewModelScope.launch {
            repo.ensureDefaultsSeeded()
            val storedTabs = repo.loadTabs()
            if (storedTabs.isEmpty()) {
                val id = repo.insertTab(
                    TabEntity(
                        title = "Start Page",
                        url = START_PAGE_URL,
                        desktopMode = _uiState.value.settings.desktopModeDefault,
                        position = 0,
                        isActive = true
                    )
                )
                _uiState.update {
                    it.copy(
                        tabs = listOf(
                            BrowserTabState(
                                id = id,
                                title = "Start Page",
                                url = START_PAGE_URL,
                                desktopMode = it.settings.desktopModeDefault
                            )
                        ),
                        activeTabId = id,
                        isReady = true
                    )
                }
            } else {
                val activeId = storedTabs.firstOrNull { it.isActive }?.id ?: storedTabs.first().id
                _uiState.update {
                    it.copy(
                        tabs = storedTabs.map { t ->
                            BrowserTabState(
                                id = t.id,
                                title = t.title,
                                url = t.url,
                                desktopMode = t.desktopMode
                            )
                        },
                        activeTabId = activeId,
                        isReady = true
                    )
                }
            }
        }

        viewModelScope.launch {
            repo.quickLinks.collect { links ->
                _uiState.update { it.copy(quickLinks = links) }
            }
        }
        viewModelScope.launch {
            repo.bookmarks.collect { items ->
                _uiState.update { it.copy(bookmarks = items) }
            }
        }
        viewModelScope.launch {
            repo.history.collect { items ->
                _uiState.update { it.copy(history = items) }
            }
        }
        viewModelScope.launch {
            repo.siteOverrides.collect { items ->
                _uiState.update { it.copy(siteOverrides = items) }
            }
        }
        viewModelScope.launch {
            repo.videoProgress.collect { list ->
                _uiState.update { it.copy(videoProgressMap = list.associateBy { p -> p.uriString }) }
            }
        }
    }

    fun getOrRememberWebView(tabId: Long, creator: () -> WebView): WebView {
        return webViews.getOrPut(tabId) { creator() }
    }

    fun peekWebView(tabId: Long): WebView? = webViews[tabId]

    fun effectiveDesktopMode(tab: BrowserTabState): Boolean {
        val host = UrlNormalizer.extractHost(tab.url)
        val override = host?.let { h -> _uiState.value.siteOverrides.firstOrNull { it.host == h } }
        return override?.desktopMode ?: tab.desktopMode
    }

    fun effectiveWidevineL3(url: String): Boolean {
        val host = UrlNormalizer.extractHost(url)
        val override = host?.let { h -> _uiState.value.siteOverrides.firstOrNull { it.host == h } }
        return override?.forceWidevineL3 ?: _uiState.value.settings.widevineL3Enabled
    }

    fun navigate(rawInput: String, targetTabId: Long? = _uiState.value.activeTabId) {
        val tabId = targetTabId ?: return
        val normalized = UrlNormalizer.normalizeInput(rawInput, _uiState.value.settings.searchEngine)
        val newTitle = if (normalized == START_PAGE_URL) "Start Page" else UrlNormalizer.displayHost(normalized)

        _uiState.update { state ->
            state.copy(
                tabs = state.tabs.map { tab ->
                    if (tab.id == tabId) tab.copy(url = normalized, title = newTitle, progress = 0) else tab
                }
            )
        }
        persistTab(tabId)

        if (normalized != START_PAGE_URL) {
            webViews[tabId]?.let { wv ->
                WebViewFactory.applyUserAgent(
                    wv,
                    _uiState.value.settings.userAgentProfile,
                    effectiveDesktopMode(_uiState.value.tabs.first { it.id == tabId }),
                    _uiState.value.settings.customUserAgent
                )
                WebViewFactory.applyWidevineL3Script(wv, effectiveWidevineL3(normalized))
                WebViewFactory.applyAutoFullscreenScript(wv, _uiState.value.settings.autoFullscreenVideos)
                wv.loadUrl(normalized)
            }
        }
    }

    fun goHome() = navigate(START_PAGE_URL)

    fun goBack() {
        val tab = _uiState.value.activeTab ?: return
        val wv = webViews[tab.id]
        if (tab.url != START_PAGE_URL && wv != null && wv.canGoBack()) {
            wv.goBack()
        } else if (tab.url != START_PAGE_URL) {
            goHome()
        }
    }

    fun goForward() {
        val tab = _uiState.value.activeTab ?: return
        webViews[tab.id]?.takeIf { it.canGoForward() }?.goForward()
    }

    fun reload() {
        val tab = _uiState.value.activeTab ?: return
        if (tab.url != START_PAGE_URL) {
            webViews[tab.id]?.reload()
        }
    }

    fun toggleDesktopModeForActiveTab() {
        val tab = _uiState.value.activeTab ?: return
        val next = !tab.desktopMode
        _uiState.update { state ->
            state.copy(tabs = state.tabs.map { if (it.id == tab.id) it.copy(desktopMode = next) else it })
        }
        persistTab(tab.id)
        webViews[tab.id]?.let { wv ->
            WebViewFactory.applyUserAgent(
                wv,
                _uiState.value.settings.userAgentProfile,
                next,
                _uiState.value.settings.customUserAgent
            )
            if (tab.url != START_PAGE_URL) wv.reload()
        }
        showToast(if (next) "Desktop mode ON" else "Desktop mode OFF")
    }

    fun onWebUrlChanged(tabId: Long, url: String) {
        _uiState.update { state ->
            state.copy(
                tabs = state.tabs.map {
                    if (it.id == tabId && it.url != START_PAGE_URL) it.copy(url = url) else it
                }
            )
        }
        persistTab(tabId)
    }

    fun onWebTitleChanged(tabId: Long, title: String) {
        _uiState.update { state ->
            state.copy(tabs = state.tabs.map { if (it.id == tabId) it.copy(title = title) else it })
        }
        persistTab(tabId)
    }

    fun onWebProgressChanged(tabId: Long, progress: Int) {
        _uiState.update { state ->
            state.copy(tabs = state.tabs.map { if (it.id == tabId) it.copy(progress = progress) else it })
        }
    }

    fun onWebNavigationChanged(tabId: Long, canGoBack: Boolean, canGoForward: Boolean) {
        _uiState.update { state ->
            state.copy(
                tabs = state.tabs.map {
                    if (it.id == tabId) it.copy(canGoBack = canGoBack, canGoForward = canGoForward) else it
                }
            )
        }
    }

    fun onPageVisited(title: String, url: String) {
        viewModelScope.launch {
            repo.recordHistory(title, url)
        }
    }

    fun onFaviconUpdated(url: String, bitmap: Bitmap) {
        _uiState.update { it.copy(faviconRevision = it.faviconRevision + 1) }
    }

    fun openNewTab(initialUrl: String = START_PAGE_URL, desktopMode: Boolean = _uiState.value.settings.desktopModeDefault) {
        viewModelScope.launch {
            val position = _uiState.value.tabs.size
            val title = if (initialUrl == START_PAGE_URL) "Start Page" else UrlNormalizer.displayHost(initialUrl)
            val id = repo.insertTab(
                TabEntity(
                    title = title,
                    url = initialUrl,
                    desktopMode = desktopMode,
                    position = position,
                    isActive = true
                )
            )
            repo.setActiveTab(id)
            _uiState.update { state ->
                state.copy(
                    tabs = state.tabs + BrowserTabState(
                        id = id,
                        title = title,
                        url = initialUrl,
                        desktopMode = desktopMode
                    ),
                    activeTabId = id,
                    showTabsSheet = false
                )
            }
        }
    }

    fun selectTab(tabId: Long) {
        viewModelScope.launch { repo.setActiveTab(tabId) }
        _uiState.update { it.copy(activeTabId = tabId, showTabsSheet = false) }
    }

    fun closeTab(tabId: Long) {
        val current = _uiState.value.tabs
        val closing = current.firstOrNull { it.id == tabId } ?: return
        webViews.remove(tabId)?.destroy()

        viewModelScope.launch {
            repo.deleteTab(tabId)
            val remaining = current.filterNot { it.id == tabId }
            val closedHistory = (listOf(ClosedTabRecord(closing.title, closing.url, closing.desktopMode)) + _uiState.value.closedTabs).take(10)
            if (remaining.isEmpty()) {
                val newId = repo.insertTab(
                    TabEntity(
                        title = "Start Page",
                        url = START_PAGE_URL,
                        desktopMode = _uiState.value.settings.desktopModeDefault,
                        position = 0,
                        isActive = true
                    )
                )
                _uiState.update {
                    it.copy(
                        tabs = listOf(BrowserTabState(newId, "Start Page", START_PAGE_URL, it.settings.desktopModeDefault)),
                        activeTabId = newId,
                        closedTabs = if (closing.url != START_PAGE_URL) closedHistory else it.closedTabs
                    )
                }
            } else {
                val nextActive = if (_uiState.value.activeTabId == tabId) remaining.last().id else _uiState.value.activeTabId
                nextActive?.let { repo.setActiveTab(it) }
                _uiState.update {
                    it.copy(
                        tabs = remaining,
                        activeTabId = nextActive,
                        closedTabs = if (closing.url != START_PAGE_URL) closedHistory else it.closedTabs
                    )
                }
            }
        }
    }

    fun restoreLastClosedTab() {
        val record = _uiState.value.closedTabs.firstOrNull() ?: return
        _uiState.update { it.copy(closedTabs = it.closedTabs.drop(1)) }
        openNewTab(record.url, record.desktopMode)
    }

    fun toggleBookmarkActive() {
        val tab = _uiState.value.activeTab ?: return
        if (tab.url == START_PAGE_URL) return
        viewModelScope.launch {
            val added = repo.toggleBookmark(tab.title, tab.url)
            showToast(if (added) "Bookmark saved" else "Bookmark removed")
        }
    }

    fun togglePinActiveToHome() {
        val tab = _uiState.value.activeTab ?: return
        if (tab.url == START_PAGE_URL) return
        val host = UrlNormalizer.extractHost(tab.url) ?: return
        val existing = _uiState.value.quickLinks.firstOrNull { UrlNormalizer.extractHost(it.url) == host }
        viewModelScope.launch {
            if (existing != null) {
                repo.deleteQuickLink(existing)
                showToast("Removed ${existing.title} from Cockpit Home")
            } else {
                val originUrl = runCatching {
                    val uri = java.net.URI(tab.url)
                    val scheme = uri.scheme ?: "https"
                    val authority = uri.authority ?: host
                    "$scheme://$authority"
                }.getOrDefault("https://$host")
                val label = host
                    .substringBefore('.')
                    .replaceFirstChar { it.uppercaseChar() }
                repo.addQuickLink(label, originUrl, "#38BDF8")
                showToast("Added $label to Cockpit Home")
            }
        }
    }

    fun deleteBookmark(bookmark: BookmarkEntity) {
        viewModelScope.launch { repo.deleteBookmark(bookmark) }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch { repo.deleteHistoryItem(id) }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repo.clearHistory()
            showToast("History cleared")
        }
    }

    fun clearSiteData() {
        webViews.values.forEach { WebViewFactory.clearSiteData(it) }
        FaviconCache.clear(app)
        _uiState.update { it.copy(faviconRevision = it.faviconRevision + 1) }
        showToast("Cookies, cache & site icons cleared")
    }

    fun addQuickLink(title: String, rawUrl: String, accentHex: String = "#38BDF8") {
        val url = UrlNormalizer.normalizeInput(rawUrl, _uiState.value.settings.searchEngine)
        if (url == START_PAGE_URL) return
        viewModelScope.launch {
            repo.addQuickLink(title.ifBlank { UrlNormalizer.displayHost(url) }, url, accentHex)
            showToast("Added to Start Page")
        }
    }

    fun updateQuickLink(item: QuickLinkEntity) {
        viewModelScope.launch { repo.updateQuickLink(item) }
    }

    fun deleteQuickLink(item: QuickLinkEntity) {
        viewModelScope.launch { repo.deleteQuickLink(item) }
    }

    fun moveQuickLink(fromIndex: Int, toIndex: Int) {
        viewModelScope.launch { repo.moveQuickLink(fromIndex, toIndex) }
    }

    fun updateSettings(transform: (BrowserSettings) -> BrowserSettings) {
        val updated = transform(_uiState.value.settings)
        prefs.save(updated)
        _uiState.update { it.copy(settings = updated) }

        // Apply live changes to open WebViews
        _uiState.value.tabs.forEach { tab ->
            webViews[tab.id]?.let { wv ->
                wv.settings.textZoom = updated.uiScalePercent.coerceIn(75, 160)
                WebViewFactory.applyUserAgent(
                    wv,
                    updated.userAgentProfile,
                    effectiveDesktopMode(tab),
                    updated.customUserAgent
                )
                WebViewFactory.applyWidevineL3Script(wv, effectiveWidevineL3(tab.url))
                WebViewFactory.applyAutoFullscreenScript(wv, updated.autoFullscreenVideos)
                WebViewFactory.applyWebAudioEq(wv, updated.eqSettings)
            }
        }
    }

    fun setSiteOverride(host: String, desktopMode: Boolean?, forceWidevineL3: Boolean?) {
        val cleanHost = host.trim().lowercase().removePrefix("www.")
        if (cleanHost.isEmpty()) return
        viewModelScope.launch {
            if (desktopMode == null && forceWidevineL3 == null) {
                repo.deleteSiteOverride(cleanHost)
            } else {
                repo.upsertSiteOverride(
                    SiteOverrideEntity(
                        host = cleanHost,
                        desktopMode = desktopMode,
                        forceWidevineL3 = forceWidevineL3
                    )
                )
            }
            showToast("Saved override for $cleanHost")
        }
    }

    fun deleteSiteOverride(host: String) {
        viewModelScope.launch { repo.deleteSiteOverride(host) }
    }

    fun setShowTabsSheet(show: Boolean) = _uiState.update { it.copy(showTabsSheet = show) }
    fun setShowLibrarySheet(show: Boolean) = _uiState.update { it.copy(showLibrarySheet = show) }
    fun setShowSettingsSheet(show: Boolean) = _uiState.update { it.copy(showSettingsSheet = show) }
    fun setShowEqualizerSheet(show: Boolean) = _uiState.update { it.copy(showEqualizerSheet = show) }
    fun setShowSetupGuide(show: Boolean) = _uiState.update { it.copy(showSetupGuide = show) }

    fun updateEqSettings(eqSettings: EqSettings) {
        updateSettings { it.copy(eqSettings = eqSettings.normalized()) }
    }

    fun openLocalVideos() = _uiState.update { it.copy(showLocalVideos = true) }
    fun closeLocalVideos() = _uiState.update { it.copy(showLocalVideos = false) }

    fun playLocalVideo(uri: Uri, title: String) {
        val resumeMs = _uiState.value.videoProgressMap[uri.toString()]?.positionMs ?: 0L
        _uiState.update {
            it.copy(
                activeVideo = ActiveVideoRequest(
                    uri = uri,
                    title = title,
                    initialPositionMs = resumeMs
                )
            )
        }
    }

    fun closeVideoPlayer() = _uiState.update { it.copy(activeVideo = null) }

    fun saveVideoProgress(uriString: String, title: String, positionMs: Long, durationMs: Long) {
        viewModelScope.launch {
            repo.saveVideoProgress(uriString, title, positionMs, durationMs)
        }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    private fun persistTab(tabId: Long) {
        val tab = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        viewModelScope.launch {
            repo.updateTab(
                TabEntity(
                    id = tab.id,
                    title = tab.title,
                    url = tab.url,
                    desktopMode = tab.desktopMode,
                    position = _uiState.value.tabs.indexOfFirst { it.id == tabId }.coerceAtLeast(0),
                    isActive = tab.id == _uiState.value.activeTabId
                )
            )
        }
    }

    override fun onCleared() {
        webViews.values.forEach { it.destroy() }
        webViews.clear()
        super.onCleared()
    }
}
