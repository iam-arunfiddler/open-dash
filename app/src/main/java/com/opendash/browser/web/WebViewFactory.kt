package com.opendash.browser.web

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.http.SslError
import android.os.Message
import android.view.View
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.ScriptHandler
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.opendash.browser.R
import com.opendash.browser.audio.EqSettings
import com.opendash.browser.model.UserAgentProfile

data class WebCallbacks(
    val onUrlChange: (String) -> Unit = {},
    val onTitleChange: (String) -> Unit = {},
    val onProgressChange: (Int) -> Unit = {},
    val onNavigationStateChange: (canGoBack: Boolean, canGoForward: Boolean) -> Unit = { _, _ -> },
    val onPageVisited: (title: String, url: String) -> Unit = { _, _ -> },
    val onFavicon: (url: String, bitmap: Bitmap) -> Unit = { _, _ -> },
    val onEnterFullscreen: (View, WebChromeClient.CustomViewCallback) -> Unit = { _, _ -> },
    val onExitFullscreen: () -> Unit = {},
    val onOpenNewWindow: (String) -> Unit = {},
    val onAudioPermissionRequest: (PermissionRequest) -> Unit = { it.deny() },
    val onSslErrorWarning: (SslError, SslErrorHandler) -> Unit = { _, handler -> handler.cancel() }
)

object WebViewFactory {
    @SuppressLint("SetJavaScriptEnabled")
    fun create(
        context: Context,
        callbacks: WebCallbacks,
        userAgentProfile: UserAgentProfile,
        desktopMode: Boolean,
        customUserAgent: String,
        widevineL3Enabled: Boolean,
        autoFullscreenVideos: Boolean,
        eqSettings: EqSettings,
        uiScalePercent: Int
    ): WebView {
        return WebView(context).apply {
            setBackgroundColor(Color.BLACK)
            isHorizontalScrollBarEnabled = false
            isVerticalScrollBarEnabled = true
            setTag(R.id.webview_original_ua_tag, settings.userAgentString)

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                mediaPlaybackRequiresUserGesture = false
                javaScriptCanOpenWindowsAutomatically = true
                setSupportMultipleWindows(true)
                setSupportZoom(true)
                builtInZoomControls = true
                displayZoomControls = false
                useWideViewPort = true
                loadWithOverviewMode = true
                cacheMode = WebSettings.LOAD_DEFAULT
                allowContentAccess = true
                allowFileAccess = false
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                safeBrowsingEnabled = true
                offscreenPreRaster = true
                textZoom = 100
            }

            applyUserAgent(this, userAgentProfile, desktopMode, customUserAgent)
            applyWidevineL3Script(this, widevineL3Enabled)
            applyAutoFullscreenScript(this, autoFullscreenVideos)
            applyWebAudioEq(this, eqSettings)
            applyPageScale(this, uiScalePercent)

            val webView = this
            CookieManager.getInstance().apply {
                setAcceptCookie(true)
                setAcceptThirdPartyCookies(webView, true)
            }

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    request: WebResourceRequest
                ): Boolean {
                    val scheme = request.url.scheme?.lowercase() ?: return false
                    if (scheme == "http" || scheme == "https" || scheme == "about") {
                        return false
                    }
                    // Keep navigation inside the browser rather than bouncing out to external apps
                    return true
                }

                override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                    if (!url.isNullOrBlank()) {
                        callbacks.onUrlChange(url)
                    }
                    callbacks.onNavigationStateChange(view.canGoBack(), view.canGoForward())
                }

                override fun onPageFinished(view: WebView, url: String?) {
                    view.evaluateJavascript(
                        "(function(){if(window.__opendashScalePct&&document.documentElement&&!document.fullscreenElement&&!document.webkitFullscreenElement){document.documentElement.style.zoom=window.__opendashScalePct;}})();",
                        null
                    )
                    if (!url.isNullOrBlank()) {
                        callbacks.onUrlChange(url)
                        callbacks.onPageVisited(view.title ?: url, url)
                    }
                    callbacks.onNavigationStateChange(view.canGoBack(), view.canGoForward())
                }

                override fun onReceivedSslError(
                    view: WebView,
                    handler: SslErrorHandler,
                    error: SslError
                ) {
                    callbacks.onSslErrorWarning(error, handler)
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    callbacks.onProgressChange(newProgress)
                }

                override fun onReceivedTitle(view: WebView?, title: String?) {
                    if (!title.isNullOrBlank()) callbacks.onTitleChange(title)
                }

                override fun onReceivedIcon(view: WebView?, icon: Bitmap?) {
                    val pageUrl = view?.url ?: return
                    if (icon != null) {
                        FaviconCache.save(context, pageUrl, icon)
                        callbacks.onFavicon(pageUrl, icon)
                    }
                }

                override fun getDefaultVideoPoster(): Bitmap {
                    return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
                }

                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                    if (view != null && callback != null) {
                        callbacks.onEnterFullscreen(view, callback)
                    }
                }

                override fun onHideCustomView() {
                    callbacks.onExitFullscreen()
                }

                override fun onPermissionRequest(request: PermissionRequest?) {
                    request ?: return
                    val resources = request.resources
                    val hasProtectedMedia = resources.contains(PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID)
                    val hasAudio = resources.contains(PermissionRequest.RESOURCE_AUDIO_CAPTURE)

                    if (hasAudio) {
                        callbacks.onAudioPermissionRequest(request)
                    } else if (hasProtectedMedia) {
                        request.grant(arrayOf(PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID))
                    } else {
                        request.deny()
                    }
                }

                override fun onGeolocationPermissionsShowPrompt(
                    origin: String?,
                    callback: GeolocationPermissions.Callback?
                ) {
                    callback?.invoke(origin, false, false)
                }

                override fun onCreateWindow(
                    view: WebView?,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: Message?
                ): Boolean {
                    val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                    val temp = WebView(context)
                    temp.webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            v: WebView,
                            req: WebResourceRequest
                        ): Boolean {
                            val target = req.url?.toString()
                            if (!target.isNullOrBlank() && target.startsWith("http")) {
                                callbacks.onOpenNewWindow(target)
                            }
                            temp.destroy()
                            return true
                        }
                    }
                    transport.webView = temp
                    resultMsg.sendToTarget()
                    return true
                }
            }
        }
    }

    fun applyUserAgent(
        webView: WebView,
        profile: UserAgentProfile,
        desktopMode: Boolean,
        customUserAgent: String
    ) {
        val original = (webView.getTag(R.id.webview_original_ua_tag) as? String)
            ?: webView.settings.userAgentString
        val resolved = UserAgentProvider.resolve(original, profile, desktopMode, customUserAgent)
        if (webView.settings.userAgentString != resolved) {
            webView.settings.userAgentString = resolved
        }
        UserAgentProvider.applyUserAgentMetadata(webView, original, profile, desktopMode, resolved)
    }

    fun applyWidevineL3Script(webView: WebView, enabled: Boolean) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) return
        val existing = webView.getTag(R.id.webview_drm_script_tag) as? ScriptHandler
        if (enabled && existing == null) {
            val handler = WebViewCompat.addDocumentStartJavaScript(
                webView,
                WidevineL3Script.SOURCE,
                setOf("*")
            )
            webView.setTag(R.id.webview_drm_script_tag, handler)
        } else if (!enabled && existing != null) {
            existing.remove()
            webView.setTag(R.id.webview_drm_script_tag, null)
        }
    }

    fun applyAutoFullscreenScript(webView: WebView, enabled: Boolean) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) return
        val existing = webView.getTag(R.id.webview_auto_fs_script_tag) as? ScriptHandler
        if (enabled && existing == null) {
            val handler = WebViewCompat.addDocumentStartJavaScript(
                webView,
                AutoFullscreenScript.SOURCE,
                setOf("*")
            )
            webView.setTag(R.id.webview_auto_fs_script_tag, handler)
        } else if (!enabled && existing != null) {
            existing.remove()
            webView.setTag(R.id.webview_auto_fs_script_tag, null)
        }
    }

    fun applyWebAudioEq(webView: WebView, eqSettings: EqSettings) {
        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            val existing = webView.getTag(R.id.webview_eq_script_tag) as? ScriptHandler
            existing?.remove()
            val handler = WebViewCompat.addDocumentStartJavaScript(
                webView,
                WebAudioEqScript.buildInitJs(eqSettings),
                setOf("*")
            )
            webView.setTag(R.id.webview_eq_script_tag, handler)
        }
        webView.evaluateJavascript(WebAudioEqScript.buildUpdateJs(eqSettings), null)
    }

    fun applyPageScale(webView: WebView, scalePercent: Int) {
        val clamped = scalePercent.coerceIn(75, 160)
        val zoomValue = "$clamped%"
        val initJs = """
            (function() {
                window.__opendashScalePct = '$zoomValue';
                function applyScale() {
                    if (!document.documentElement) return;
                    var inFs = !!(document.fullscreenElement || document.webkitFullscreenElement);
                    document.documentElement.style.zoom = inFs ? '' : (window.__opendashScalePct || '$zoomValue');
                }
                applyScale();
                if (!window.__opendashScaleHooked) {
                    window.__opendashScaleHooked = true;
                    document.addEventListener('DOMContentLoaded', applyScale, true);
                    document.addEventListener('fullscreenchange', applyScale, true);
                    document.addEventListener('webkitfullscreenchange', applyScale, true);
                }
            })();
        """.trimIndent()

        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            val existing = webView.getTag(R.id.webview_page_scale_script_tag) as? ScriptHandler
            existing?.remove()
            val handler = WebViewCompat.addDocumentStartJavaScript(webView, initJs, setOf("*"))
            webView.setTag(R.id.webview_page_scale_script_tag, handler)
        }
        webView.settings.textZoom = 100
        webView.evaluateJavascript(initJs, null)
    }

    fun clearSiteData(webView: WebView?) {
        clearAllSiteData(listOfNotNull(webView))
    }

    fun clearAllSiteData(webViews: Collection<WebView>) {
        val cm = CookieManager.getInstance()
        cm.removeSessionCookies(null)
        cm.removeAllCookies { cm.flush() }
        cm.flush()
        WebStorage.getInstance().deleteAllData()
        webViews.forEach { wv ->
            wv.evaluateJavascript(
                "try{localStorage.clear();sessionStorage.clear();}catch(_){}",
                null
            )
            wv.clearCache(true)
            wv.clearFormData()
            wv.clearHistory()
            val currentUrl = wv.url
            if (!currentUrl.isNullOrBlank() && currentUrl.startsWith("http")) {
                wv.reload()
            }
        }
    }
}
