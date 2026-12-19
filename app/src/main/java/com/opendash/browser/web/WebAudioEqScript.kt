package com.opendash.browser.web

import com.opendash.browser.audio.EqConstants
import com.opendash.browser.audio.EqSettings

/**
 * Live 5-band Web Audio API equalizer for non-DRM HTML5 video/audio elements (e.g. YouTube).
 *
 * Intentionally skips DRM-protected sites (Netflix, Prime Video) and any media element
 * with active EME mediaKeys so encrypted audio is never muted by Chromium's cross-origin
 * / DRM Web Audio restrictions.
 */
object WebAudioEqScript {
    fun buildInitJs(settings: EqSettings): String {
        val safe = settings.normalized()
        val bandsCsv = safe.bandsDb.joinToString(",")
        val freqsCsv = EqConstants.BAND_FREQUENCIES_HZ.joinToString(",")
        return """
            (function() {
                const host = (location.hostname || '').toLowerCase();
                if (
                    host.includes('netflix.com') ||
                    host.includes('primevideo.com') ||
                    host.includes('amazon.') ||
                    host.includes('sonyliv.com') ||
                    host.includes('hotstar.com') ||
                    host.includes('jiocinema.com') ||
                    host.includes('zee5.com') ||
                    host.includes('disneyplus.com')
                ) {
                    return;
                }

                window.__opendashEqState = {
                    enabled: ${safe.enabled},
                    bandsDb: [$bandsCsv],
                    bassBoostPercent: ${safe.bassBoostPercent},
                    preampDb: ${safe.preampDb}
                };

                if (window.__opendashEqInstalled) {
                    if (window.__opendashApplyEq) window.__opendashApplyEq(window.__opendashEqState);
                    return;
                }
                window.__opendashEqInstalled = true;

                const freqs = [$freqsCsv];
                let ctx = null;
                let preamp = null;
                let filters = [];
                const hooked = new WeakSet();

                function ensureGraph() {
                    if (ctx) return true;
                    const AudioCtx = window.AudioContext || window.webkitAudioContext;
                    if (!AudioCtx) return false;
                    try {
                        ctx = new AudioCtx();
                        preamp = ctx.createGain();
                        filters = freqs.map(function(freq, idx) {
                            const f = ctx.createBiquadFilter();
                            f.type = idx === 0 ? 'lowshelf' : (idx === freqs.length - 1 ? 'highshelf' : 'peaking');
                            f.frequency.value = freq;
                            f.Q.value = idx === 0 || idx === freqs.length - 1 ? 0.8 : 1.1;
                            f.gain.value = 0;
                            return f;
                        });
                        preamp.connect(filters[0]);
                        for (let i = 0; i < filters.length - 1; i++) {
                            filters[i].connect(filters[i + 1]);
                        }
                        filters[filters.length - 1].connect(ctx.destination);
                        applyParams(window.__opendashEqState);
                        return true;
                    } catch (_) {
                        return false;
                    }
                }

                function applyParams(st) {
                    if (!st) return;
                    window.__opendashEqState = st;
                    if (!ctx || !preamp || !filters.length) return;
                    try {
                        if (!st.enabled) {
                            preamp.gain.value = 1.0;
                            filters.forEach(function(f) { f.gain.value = 0; });
                            return;
                        }
                        const boostLow = (st.bassBoostPercent || 0) * 0.06; // up to +6 dB shelf
                        const linear = Math.pow(10, (st.preampDb || 0) / 20);
                        preamp.gain.value = linear;
                        filters.forEach(function(f, idx) {
                            const raw = (st.bandsDb && st.bandsDb[idx]) || 0;
                            f.gain.value = idx === 0 ? Math.min(12, raw + boostLow) : raw;
                        });
                    } catch (_) {}
                }

                function tryHook(el) {
                    if (!el || hooked.has(el)) return;
                    if (!window.__opendashEqState || !window.__opendashEqState.enabled) return;
                    if (el.mediaKeys) return; // Never touch DRM media
                    try {
                        if (!ensureGraph()) return;
                        if (ctx.state === 'suspended') {
                            ctx.resume().catch(function() {});
                        }
                        const src = ctx.createMediaElementSource(el);
                        src.connect(preamp);
                        hooked.add(el);
                    } catch (_) {}
                }

                window.__opendashApplyEq = function(st) {
                    applyParams(st);
                    if (st && st.enabled) {
                        document.querySelectorAll('video, audio').forEach(tryHook);
                    }
                };

                document.addEventListener('play', function(e) {
                    const el = e.target;
                    if (el && (el.tagName === 'VIDEO' || el.tagName === 'AUDIO')) {
                        tryHook(el);
                    }
                }, true);
            })();
        """.trimIndent()
    }

    fun buildUpdateJs(settings: EqSettings): String {
        val safe = settings.normalized()
        val bandsCsv = safe.bandsDb.joinToString(",")
        return "if (window.__opendashApplyEq) { window.__opendashApplyEq({ enabled: ${safe.enabled}, bandsDb: [$bandsCsv], bassBoostPercent: ${safe.bassBoostPercent}, preampDb: ${safe.preampDb} }); }"
    }
}
