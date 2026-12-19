package com.opendash.browser.web

/**
 * Automatically enters fullscreen (or full-viewport cinema mode when the browser
 * blocks requestFullscreen() without direct user activation) when a video starts
 * playing on YouTube, streaming sites, or standard HTML5 players.
 *
 * Exiting fullscreen sets a per-video flag so the user can browse comments or
 * related videos without being forced back into fullscreen until another video starts.
 */
object AutoFullscreenScript {
    val SOURCE: String = """
        (function() {
            const flag = '__opendash_auto_fs_v1__';
            if (window[flag]) return;
            window[flag] = true;

            let dismissedForKey = null;
            let lastUrl = location.href;
            let theaterActive = false;
            let theaterTarget = null;
            let savedStyle = '';
            let lastTapAt = 0;

            // Track genuine taps so requestFullscreen() works when triggered on click/play
            document.addEventListener('pointerdown', function() {
                lastTapAt = Date.now();
            }, true);

            function videoKey(video) {
                return location.href + '|' + (video ? (video.currentSrc || video.src || '') : '');
            }

            function ensureTheaterStyle() {
                if (document.getElementById('__opendash_fs_style__')) return;
                const style = document.createElement('style');
                style.id = '__opendash_fs_style__';
                style.textContent = [
                    '.__opendash_theater__ {',
                    '  position: fixed !important;',
                    '  inset: 0 !important;',
                    '  width: 100vw !important;',
                    '  height: 100vh !important;',
                    '  max-width: none !important;',
                    '  max-height: none !important;',
                    '  margin: 0 !important;',
                    '  padding: 0 !important;',
                    '  z-index: 2147483640 !important;',
                    '  background: #000 !important;',
                    '  object-fit: contain !important;',
                    '}',
                    '.__opendash_theater__ video {',
                    '  width: 100% !important;',
                    '  height: 100% !important;',
                    '  max-width: none !important;',
                    '  max-height: none !important;',
                    '  object-fit: contain !important;',
                    '}',
                    'body.__opendash_no_scroll__ {',
                    '  overflow: hidden !important;',
                    '}'
                ].join('\n');
                (document.head || document.documentElement).appendChild(style);
            }

            function pickContainer(video) {
                const host = location.hostname || '';
                if (host.includes('youtube.com')) {
                    return document.querySelector('#player-container-id')
                        || document.querySelector('#movie_player')
                        || document.querySelector('.html5-video-player')
                        || video;
                }
                return video;
            }

            function enterTheater(video) {
                if (theaterActive || document.fullscreenElement || document.webkitFullscreenElement) return;
                ensureTheaterStyle();
                const target = pickContainer(video);
                if (!target) return;
                theaterTarget = target;
                savedStyle = target.getAttribute('style') || '';
                target.classList.add('__opendash_theater__');
                document.body && document.body.classList.add('__opendash_no_scroll__');
                theaterActive = true;
                try {
                    if (window.OpenDashHost && window.OpenDashHost.onCinemaModeChanged) {
                        window.OpenDashHost.onCinemaModeChanged(true);
                    }
                } catch (_) {}
            }

            function exitTheater(markDismissed) {
                if (markDismissed) {
                    const v = document.querySelector('video');
                    dismissedForKey = videoKey(v);
                }
                if (theaterTarget) {
                    theaterTarget.classList.remove('__opendash_theater__');
                    if (savedStyle) {
                        theaterTarget.setAttribute('style', savedStyle);
                    }
                    theaterTarget = null;
                }
                document.body && document.body.classList.remove('__opendash_no_scroll__');
                if (theaterActive) {
                    theaterActive = false;
                    try {
                        if (window.OpenDashHost && window.OpenDashHost.onCinemaModeChanged) {
                            window.OpenDashHost.onCinemaModeChanged(false);
                        }
                    } catch (_) {}
                }
            }

            window.__opendashExitFullscreen = function() {
                exitTheater(true);
                try {
                    if (document.fullscreenElement && document.exitFullscreen) {
                        document.exitFullscreen().catch(function() {});
                    } else if (document.webkitFullscreenElement && document.webkitExitFullscreen) {
                        document.webkitExitFullscreen();
                    }
                } catch (_) {}
            };

            function isWatchContext() {
                const host = location.hostname || '';
                const path = location.pathname || '';
                if (host.includes('youtube.com')) {
                    return path.startsWith('/watch') || path.startsWith('/shorts') || path.startsWith('/live');
                }
                return true;
            }

            function isMeaningfulVideo(video) {
                if (!video) return false;
                if (video.muted && (video.loop || !video.controls)) return false; // skip ambient/preview loops
                const rect = video.getBoundingClientRect ? video.getBoundingClientRect() : null;
                if (rect && rect.width > 0 && rect.height > 0 && (rect.width < 120 || rect.height < 80)) {
                    return false;
                }
                return true;
            }

            function tryEnterFullscreen(video) {
                if (!isWatchContext() || !isMeaningfulVideo(video)) return;
                if (document.fullscreenElement || document.webkitFullscreenElement || theaterActive) return;
                const key = videoKey(video);
                if (dismissedForKey === key) return;

                const host = location.hostname || '';
                // If user just tapped, try native browser fullscreen first (gives full OS player chrome)
                const recentGesture = (Date.now() - lastTapAt) < 4000;
                if (recentGesture) {
                    if (host.includes('youtube.com')) {
                        const fsBtn = document.querySelector('.fullscreen-icon, .ytp-fullscreen-button, button[aria-label*="full screen" i], button[aria-label*="fullscreen" i]');
                        if (fsBtn && typeof fsBtn.click === 'function') {
                            try {
                                fsBtn.click();
                                setTimeout(function() {
                                    if (!document.fullscreenElement && !document.webkitFullscreenElement && !video.paused) {
                                        enterTheater(video);
                                    }
                                }, 350);
                                return;
                            } catch (_) {}
                        }
                    }

                    const container = pickContainer(video);
                    const req = (container && (container.requestFullscreen || container.webkitRequestFullscreen))
                        || video.requestFullscreen
                        || video.webkitRequestFullscreen;
                    if (typeof req === 'function') {
                        try {
                            const p = req.call(container || video);
                            if (p && typeof p.catch === 'function') {
                                p.catch(function() { enterTheater(video); });
                                return;
                            }
                            setTimeout(function() {
                                if (!document.fullscreenElement && !document.webkitFullscreenElement && !video.paused) {
                                    enterTheater(video);
                                }
                            }, 250);
                            return;
                        } catch (_) {}
                    }
                }

                // Fallback when SPA navigation / autoplay lacks fresh user activation
                enterTheater(video);
            }

            function scheduleCheck(video) {
                setTimeout(function() {
                    if (video && !video.paused) tryEnterFullscreen(video);
                }, 140);
                setTimeout(function() {
                    if (video && !video.paused && !document.fullscreenElement && !document.webkitFullscreenElement && !theaterActive) {
                        tryEnterFullscreen(video);
                    }
                }, 500);
            }

            document.addEventListener('play', function(e) {
                const video = e.target;
                if (video && video.tagName === 'VIDEO') {
                    scheduleCheck(video);
                }
            }, true);

            document.addEventListener('playing', function(e) {
                const video = e.target;
                if (video && video.tagName === 'VIDEO') {
                    scheduleCheck(video);
                }
            }, true);

            document.addEventListener('yt-navigate-finish', function() {
                dismissedForKey = null;
                setTimeout(function() {
                    const v = document.querySelector('video');
                    if (v && !v.paused) tryEnterFullscreen(v);
                }, 350);
            }, true);

            // Detect user exiting native fullscreen -> don't force back in on same video
            function onFsChange() {
                if (!document.fullscreenElement && !document.webkitFullscreenElement) {
                    const v = document.querySelector('video');
                    dismissedForKey = videoKey(v);
                } else {
                    exitTheater(false);
                }
            }
            document.addEventListener('fullscreenchange', onFsChange, true);
            document.addEventListener('webkitfullscreenchange', onFsChange, true);

            // Reset dismissal when navigating to a new video URL (SPA-safe)
            setInterval(function() {
                if (location.href !== lastUrl) {
                    lastUrl = location.href;
                    dismissedForKey = null;
                    if (theaterActive && !isWatchContext()) {
                        exitTheater(false);
                    }
                }
            }, 600);
        })();
    """.trimIndent()

    const val EXIT_JS = "if (window.__opendashExitFullscreen) { window.__opendashExitFullscreen(); }"
}
