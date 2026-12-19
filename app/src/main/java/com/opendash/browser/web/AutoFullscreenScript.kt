package com.opendash.browser.web

/**
 * Attempts to enter real native HTML5 fullscreen (triggering WebChromeClient.onShowCustomView)
 * when a meaningful video starts playing. Never uses CSS position:fixed overrides, so
 * desktop players like www.youtube.com never render a black box if fullscreen is blocked.
 */
object AutoFullscreenScript {
    val SOURCE: String = """
        (function() {
            const flag = '__opendash_auto_fs_v2__';
            if (window[flag]) return;
            window[flag] = true;

            let dismissedForKey = null;
            let lastUrl = location.href;
            let autoFullscreenAt = 0;

            function videoKey(video) {
                return location.href + '|' + (video ? (video.currentSrc || video.src || '') : '');
            }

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
                if (video.muted && (video.loop || !video.controls)) return false;
                const rect = video.getBoundingClientRect ? video.getBoundingClientRect() : null;
                if (rect && rect.width > 0 && rect.height > 0 && (rect.width < 120 || rect.height < 80)) {
                    return false;
                }
                return true;
            }

            function tryNativeFullscreen(video) {
                if (!isWatchContext() || !isMeaningfulVideo(video)) return;
                if (document.fullscreenElement || document.webkitFullscreenElement) return;
                const key = videoKey(video);
                if (dismissedForKey === key) return;

                const host = location.hostname || '';
                const isYouTube = host.includes('youtube.com');
                if (isYouTube) {
                    const fsBtn = document.querySelector(
                        '.ytp-fullscreen-button, .fullscreen-icon, button[aria-label*="Enter full screen" i], button[aria-label*="full screen" i]'
                    );
                    if (fsBtn && typeof fsBtn.click === 'function') {
                        try {
                            autoFullscreenAt = Date.now();
                            fsBtn.click();
                            return;
                        } catch (_) {}
                    }

                    // On Desktop YouTube, #movie_player preserves YouTube controls;
                    // on m.youtube.com, never call requestFullscreen() on #player-container-id / <video>
                    // as that freezes playback on the default poster without controls.
                    const moviePlayer = document.querySelector('#movie_player');
                    if (moviePlayer) {
                        const req = moviePlayer.requestFullscreen || moviePlayer.webkitRequestFullscreen;
                        if (typeof req === 'function') {
                            try {
                                autoFullscreenAt = Date.now();
                                const res = req.call(moviePlayer);
                                if (res && typeof res.catch === 'function') res.catch(function() {});
                            } catch (_) {}
                        }
                    }
                    return;
                }

                const container = (video.closest && video.closest('[class*="player" i], [id*="player" i]')) || video;
                const req = container.requestFullscreen || container.webkitRequestFullscreen;
                if (typeof req === 'function') {
                    try {
                        autoFullscreenAt = Date.now();
                        const res = req.call(container);
                        if (res && typeof res.catch === 'function') {
                            res.catch(function() {});
                        }
                    } catch (_) {}
                }
            }

            function scheduleCheck(video) {
                setTimeout(function() {
                    if (video && !video.paused) tryNativeFullscreen(video);
                }, 250);
                setTimeout(function() {
                    if (video && !video.paused && !document.fullscreenElement && !document.webkitFullscreenElement) {
                        tryNativeFullscreen(video);
                    }
                }, 750);
            }

            document.addEventListener('playing', function(e) {
                const video = e.target;
                if (video && video.tagName === 'VIDEO') {
                    scheduleCheck(video);
                }
            }, true);

            function ensurePlayingAfterAutoFs() {
                if ((Date.now() - autoFullscreenAt) > 2500) return;
                [120, 420].forEach(function(delay) {
                    setTimeout(function() {
                        if (!document.fullscreenElement && !document.webkitFullscreenElement) return;
                        const v = document.querySelector('video');
                        if (v && v.paused && !v.ended) {
                            try {
                                const p = v.play();
                                if (p && typeof p.catch === 'function') p.catch(function() {});
                            } catch (_) {}
                        }
                    }, delay);
                });
            }

            function onFsChange() {
                if (!document.fullscreenElement && !document.webkitFullscreenElement) {
                    const v = document.querySelector('video');
                    dismissedForKey = videoKey(v);
                } else {
                    ensurePlayingAfterAutoFs();
                }
            }
            document.addEventListener('fullscreenchange', onFsChange, true);
            document.addEventListener('webkitfullscreenchange', onFsChange, true);

            document.addEventListener('yt-navigate-finish', function() {
                dismissedForKey = null;
                setTimeout(function() {
                    const v = document.querySelector('video');
                    if (v && !v.paused) tryNativeFullscreen(v);
                }, 350);
            }, true);

            setInterval(function() {
                if (location.href !== lastUrl) {
                    lastUrl = location.href;
                    dismissedForKey = null;
                }
            }, 600);
        })();
    """.trimIndent()
}
