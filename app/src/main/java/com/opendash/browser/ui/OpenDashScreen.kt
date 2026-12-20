package com.opendash.browser.ui

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.net.http.SslError
import android.view.View
import android.view.ViewGroup
import android.webkit.PermissionRequest
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.opendash.browser.model.QuickActionPosition
import com.opendash.browser.model.START_PAGE_URL
import com.opendash.browser.model.UrlNormalizer
import com.opendash.browser.web.WebCallbacks
import com.opendash.browser.web.WebViewFactory

@Composable
fun OpenDashScreen(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
    onRequestAudioPermission: (PermissionRequest) -> Unit,
    onImmersiveChanged: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val activeTab = state.activeTab
    val isOnStartPage = activeTab == null || activeTab.url == START_PAGE_URL

    var addressText by remember(activeTab?.id, activeTab?.url) {
        mutableStateOf(
            if (activeTab == null || activeTab.url == START_PAGE_URL) "" else activeTab.url
        )
    }

    var fullscreenView by remember { mutableStateOf<View?>(null) }
    var fullscreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    var chromeHidden by remember { mutableStateOf(false) }
    var pendingSslDialog by remember { mutableStateOf<Pair<SslError, SslErrorHandler>?>(null) }

    val isCarMode = remember(context) {
        val uiMode = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        uiMode?.currentModeType == Configuration.UI_MODE_TYPE_CAR
    }

    LaunchedEffect(state.isReady) {
        if (state.isReady && !state.settings.setupGuideCompleted && !isCarMode) {
            viewModel.setShowSetupGuide(true)
        }
    }

    LaunchedEffect(state.toastMessage) {
        state.toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeToast()
        }
    }

    val isImmersive = fullscreenView != null || chromeHidden || state.activeVideo != null || state.showLocalVideos

    LaunchedEffect(isImmersive) {
        onImmersiveChanged(isImmersive)
    }

    LaunchedEffect(isOnStartPage, state.showLocalVideos) {
        if (isOnStartPage || state.showLocalVideos) {
            chromeHidden = false
        }
    }

    // Active offline video player opens fullscreen by default
    state.activeVideo?.let { req ->
        VideoPlayerScreen(
            uri = req.uri,
            title = req.title,
            initialPositionMs = req.initialPositionMs,
            eqSettings = state.settings.eqSettings,
            onOpenEqualizer = { viewModel.setShowEqualizerSheet(true) },
            onSaveProgress = viewModel::saveVideoProgress,
            onBack = viewModel::closeVideoPlayer
        )
        if (state.showEqualizerSheet) {
            EqualizerSheet(
                eqSettings = state.settings.eqSettings,
                onUpdateEq = viewModel::updateEqSettings,
                onDismiss = { viewModel.setShowEqualizerSheet(false) }
            )
        }
        return
    }

    BackHandler(enabled = true) {
        when {
            fullscreenView != null -> {
                fullscreenCallback?.onCustomViewHidden()
                fullscreenView = null
                fullscreenCallback = null
            }
            state.showLocalVideos -> viewModel.closeLocalVideos()
            chromeHidden -> chromeHidden = false
            activeTab != null && activeTab.url != START_PAGE_URL -> viewModel.goBack()
        }
    }

    val toolbar: @Composable () -> Unit = {
        if (activeTab != null && !isOnStartPage && !state.showLocalVideos && !chromeHidden && fullscreenView == null) {
            BrowserToolbar(
                addressText = addressText,
                onAddressChange = { addressText = it },
                onSubmitAddress = { viewModel.navigate(addressText) },
                canGoBack = true,
                canGoForward = activeTab.canGoForward,
                desktopMode = viewModel.effectiveDesktopMode(activeTab),
                isBookmarked = state.isCurrentBookmarked,
                isPinnedToHome = state.isCurrentPinnedToHome,
                tabCount = state.tabs.size,
                progress = activeTab.progress,
                onBack = viewModel::goBack,
                onForward = viewModel::goForward,
                onReload = viewModel::reload,
                onHome = viewModel::goHome,
                onToggleDesktop = viewModel::toggleDesktopModeForActiveTab,
                onToggleBookmark = viewModel::toggleBookmarkActive,
                onTogglePinToHome = viewModel::togglePinActiveToHome,
                onToggleChrome = { chromeHidden = true },
                onOpenTabs = { viewModel.setShowTabsSheet(true) },
                onOpenLibrary = { viewModel.setShowLibrarySheet(true) },
                onOpenSettings = { viewModel.setShowSettingsSheet(true) }
            )
        }
    }

    val baseDensity = LocalDensity.current
    val appScale = state.settings.uiScalePercent.coerceIn(75, 160) / 100f
    val scaledDensity = remember(baseDensity, appScale) {
        Density(density = baseDensity.density * appScale, fontScale = baseDensity.fontScale)
    }

    CompositionLocalProvider(LocalDensity provides scaledDensity) {
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = if (isImmersive) Color.Black else MaterialTheme.colorScheme.background
    ) { padding ->
        Box(
            modifier = if (isImmersive) {
                Modifier.fillMaxSize().background(Color.Black)
            } else {
                Modifier.fillMaxSize().padding(padding)
            }
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (state.settings.barPosition == QuickActionPosition.TOP) {
                    toolbar()
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when {
                        !state.isReady || activeTab == null -> {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("Loading OpenDash...")
                            }
                        }
                        state.showLocalVideos -> {
                            LocalVideosScreen(
                                progressMap = state.videoProgressMap,
                                onBack = viewModel::closeLocalVideos,
                                onPlayVideo = viewModel::playLocalVideo,
                                onOpenSettings = { viewModel.setShowSettingsSheet(true) }
                            )
                        }
                        activeTab.url == START_PAGE_URL -> {
                            StartPage(
                                quickLinks = state.quickLinks,
                                tabCount = state.tabs.size,
                                faviconRevision = state.faviconRevision,
                                onOpenUrl = { viewModel.navigate(it) },
                                onOpenLocalVideos = viewModel::openLocalVideos,
                                onOpenTabs = { viewModel.setShowTabsSheet(true) },
                                onOpenLibrary = { viewModel.setShowLibrarySheet(true) },
                                onOpenSettings = { viewModel.setShowSettingsSheet(true) },
                                onAddQuickLink = viewModel::addQuickLink,
                                onUpdateQuickLink = viewModel::updateQuickLink,
                                onDeleteQuickLink = viewModel::deleteQuickLink,
                                onMoveQuickLink = viewModel::moveQuickLink
                            )
                        }
                        else -> {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = {
                                    val wv = viewModel.getOrRememberWebView(activeTab.id) {
                                        WebViewFactory.create(
                                            context = context,
                                            callbacks = WebCallbacks(
                                                onUrlChange = { url -> viewModel.onWebUrlChanged(activeTab.id, url) },
                                                onTitleChange = { title -> viewModel.onWebTitleChanged(activeTab.id, title) },
                                                onProgressChange = { p -> viewModel.onWebProgressChanged(activeTab.id, p) },
                                                onNavigationStateChange = { back, fwd ->
                                                    viewModel.onWebNavigationChanged(activeTab.id, back, fwd)
                                                },
                                                onPageVisited = viewModel::onPageVisited,
                                                onFavicon = viewModel::onFaviconUpdated,
                                                onEnterFullscreen = { view, cb ->
                                                    fullscreenView = view
                                                    fullscreenCallback = cb
                                                },
                                                onExitFullscreen = {
                                                    fullscreenView = null
                                                    fullscreenCallback = null
                                                },
                                                onOpenNewWindow = { url -> viewModel.openNewTab(url) },
                                                onAudioPermissionRequest = onRequestAudioPermission,
                                                onSslErrorWarning = { error, handler ->
                                                    pendingSslDialog = error to handler
                                                }
                                            ),
                                            userAgentProfile = state.settings.userAgentProfile,
                                            desktopMode = viewModel.effectiveDesktopMode(activeTab),
                                            customUserAgent = state.settings.customUserAgent,
                                            widevineL3Enabled = viewModel.effectiveWidevineL3(activeTab.url),
                                            autoFullscreenVideos = state.settings.autoFullscreenVideos,
                                            eqSettings = state.settings.eqSettings,
                                            uiScalePercent = state.settings.uiScalePercent
                                        )
                                    }
                                    if (wv.parent != null) {
                                        (wv.parent as ViewGroup).removeView(wv)
                                    }
                                    if (wv.url.isNullOrBlank()) {
                                        wv.loadUrl(activeTab.url)
                                    }
                                    wv
                                },
                                update = { wv ->
                                    val expectedUrl = activeTab.url
                                    if (expectedUrl != START_PAGE_URL && wv.url.isNullOrBlank()) {
                                        wv.loadUrl(expectedUrl)
                                    }
                                }
                            )
                        }
                    }

                    if (chromeHidden && fullscreenView == null && !isOnStartPage && !state.showLocalVideos) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                        ) {
                            IconButton(onClick = {
                                chromeHidden = false
                            }) {
                                Icon(Icons.Rounded.FullscreenExit, contentDescription = "Exit fullscreen")
                            }
                        }
                    }
                }

                if (state.settings.barPosition == QuickActionPosition.BOTTOM) {
                    toolbar()
                }
            }

            // Fullscreen HTML5 video container
            fullscreenView?.let { customView ->
                AndroidView(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black),
                    factory = { ctx ->
                        FrameLayout(ctx).apply {
                            if (customView.parent != null) {
                                (customView.parent as ViewGroup).removeView(customView)
                            }
                            addView(
                                customView,
                                FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            )
                        }
                    }
                )
            }
        }
    }
    }

    if (state.showTabsSheet) {
        TabsSheet(
            tabs = state.tabs,
            activeTabId = state.activeTabId,
            canRestoreClosed = state.closedTabs.isNotEmpty(),
            onSelectTab = viewModel::selectTab,
            onCloseTab = viewModel::closeTab,
            onNewTab = { viewModel.openNewTab() },
            onRestoreClosed = viewModel::restoreLastClosedTab,
            onDismiss = { viewModel.setShowTabsSheet(false) }
        )
    }

    if (state.showLibrarySheet) {
        LibrarySheet(
            bookmarks = state.bookmarks,
            history = state.history,
            onOpenUrl = { viewModel.navigate(it) },
            onDeleteBookmark = viewModel::deleteBookmark,
            onDeleteHistoryItem = viewModel::deleteHistoryItem,
            onClearHistory = viewModel::clearHistory,
            onDismiss = { viewModel.setShowLibrarySheet(false) }
        )
    }

    if (state.showSettingsSheet) {
        SettingsSheet(
            settings = state.settings,
            currentHost = activeTab?.let { UrlNormalizer.extractHost(it.url) },
            isCurrentPinnedToHome = state.isCurrentPinnedToHome,
            siteOverrides = state.siteOverrides,
            onUpdateSettings = viewModel::updateSettings,
            onSaveSiteOverride = viewModel::setSiteOverride,
            onDeleteSiteOverride = viewModel::deleteSiteOverride,
            onTogglePinToHome = viewModel::togglePinActiveToHome,
            onOpenEqualizer = { viewModel.setShowEqualizerSheet(true) },
            onClearSiteData = viewModel::clearSiteData,
            onDismiss = { viewModel.setShowSettingsSheet(false) }
        )
    }

    if (state.showEqualizerSheet) {
        EqualizerSheet(
            eqSettings = state.settings.eqSettings,
            onUpdateEq = viewModel::updateEqSettings,
            onBackToSettings = {
                viewModel.setShowEqualizerSheet(false)
                viewModel.setShowSettingsSheet(true)
            },
            onDismiss = { viewModel.setShowEqualizerSheet(false) }
        )
    }

    if (state.showSetupGuide) {
        SetupGuideDialog(
            onMarkDone = {
                viewModel.updateSettings { it.copy(setupGuideCompleted = true) }
            },
            onDismiss = { viewModel.setShowSetupGuide(false) }
        )
    }

    pendingSslDialog?.let { (error, handler) ->
        AlertDialog(
            onDismissRequest = {
                handler.cancel()
                pendingSslDialog = null
            },
            title = { Text("SSL Certificate Warning") },
            text = {
                Text("This site's certificate could not be verified (${error.url}). Proceeding is insecure.")
            },
            confirmButton = {
                TextButton(onClick = {
                    handler.cancel()
                    pendingSslDialog = null
                }) {
                    Text("Go Back (Safe)")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    handler.proceed()
                    pendingSslDialog = null
                }) {
                    Text("Proceed Anyway", color = MaterialTheme.colorScheme.error)
                }
            }
        )
    }
}

@Composable
private fun BrowserToolbar(
    addressText: String,
    onAddressChange: (String) -> Unit,
    onSubmitAddress: () -> Unit,
    canGoBack: Boolean,
    canGoForward: Boolean,
    desktopMode: Boolean,
    isBookmarked: Boolean,
    isPinnedToHome: Boolean,
    tabCount: Int,
    progress: Int,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
    onHome: () -> Unit,
    onToggleDesktop: () -> Unit,
    onToggleBookmark: () -> Unit,
    onTogglePinToHome: () -> Unit,
    onToggleChrome: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        tonalElevation = 2.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(onClick = onBack, enabled = canGoBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                IconButton(onClick = onForward, enabled = canGoForward) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Forward")
                }
                IconButton(onClick = onReload) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reload")
                }
                IconButton(onClick = onHome) {
                    Icon(Icons.Rounded.Home, contentDescription = "Start Page")
                }

                OutlinedTextField(
                    value = addressText,
                    onValueChange = onAddressChange,
                    placeholder = { Text("Search or URL") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { onSubmitAddress() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp)
                )

                IconButton(onClick = onToggleBookmark) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = "Bookmark",
                        tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(onClick = onTogglePinToHome) {
                    Icon(
                        imageVector = if (isPinnedToHome) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                        contentDescription = if (isPinnedToHome) "Pinned on Cockpit Home" else "Add to Cockpit Home",
                        tint = if (isPinnedToHome) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(onClick = onToggleDesktop) {
                    Icon(
                        imageVector = if (desktopMode) Icons.Rounded.DesktopWindows else Icons.Rounded.Smartphone,
                        contentDescription = "Toggle Desktop Mode",
                        tint = if (desktopMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(onClick = onToggleChrome) {
                    Icon(Icons.Rounded.Fullscreen, contentDescription = "Hide toolbar")
                }
                IconButton(onClick = onOpenTabs) {
                    BadgedBox(
                        badge = {
                            if (tabCount > 1) {
                                Badge { Text("$tabCount") }
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Tab, contentDescription = "Tabs", modifier = Modifier.size(22.dp))
                    }
                }
                IconButton(onClick = onOpenLibrary) {
                    Icon(Icons.AutoMirrored.Rounded.LibraryBooks, contentDescription = "Bookmarks & History")
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                }
            }
            if (progress in 1..99) {
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier.fillMaxWidth().height(2.dp)
                )
            } else {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            }
        }
    }
}
