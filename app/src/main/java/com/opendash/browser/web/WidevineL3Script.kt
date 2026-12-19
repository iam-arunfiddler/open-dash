package com.opendash.browser.web

/**
 * Document-start helper that asks Widevine EME players for software-decoded
 * robustness (Widevine L3, SW_SECURE_DECODE) instead of hardware-protected
 * overlay surfaces (HW_SECURE_*), which often render black on projected
 * car displays. Full Widevine DRM encryption, license checks, and active
 * streaming subscriptions remain enforced by the provider.
 */
object WidevineL3Script {
    val SOURCE: String = """
        (function() {
            try {
                const host = window.location.hostname || '';
                if (
                    host === 'youtube.com' || host.endsWith('.youtube.com') ||
                    host === 'googlevideo.com' || host.endsWith('.googlevideo.com') ||
                    host === 'youtube-nocookie.com' || host.endsWith('.youtube-nocookie.com')
                ) {
                    return;
                }
            } catch (_) {}

            if (typeof navigator === 'undefined' || !navigator.requestMediaKeySystemAccess) {
                return;
            }

            const marker = '__opendash_l3_pref__';
            if (navigator[marker]) return;
            navigator[marker] = true;

            const original = navigator.requestMediaKeySystemAccess.bind(navigator);
            navigator.requestMediaKeySystemAccess = function(keySystem, configs) {
                if (keySystem !== 'com.widevine.alpha' || !configs) {
                    return original(keySystem, configs);
                }
                try {
                    const adjusted = Array.from(configs).map(function(cfg) {
                        const copy = Object.assign({}, cfg);
                        if (cfg.videoCapabilities) {
                            copy.videoCapabilities = Array.from(cfg.videoCapabilities).map(function(cap) {
                                const c = Object.assign({}, cap);
                                if (typeof c.robustness === 'string' && c.robustness.startsWith('HW_SECURE')) {
                                    c.robustness = 'SW_SECURE_DECODE';
                                }
                                return c;
                            });
                        }
                        if (cfg.audioCapabilities) {
                            copy.audioCapabilities = Array.from(cfg.audioCapabilities).map(function(cap) {
                                const c = Object.assign({}, cap);
                                if (typeof c.robustness === 'string' && c.robustness.startsWith('HW_SECURE')) {
                                    c.robustness = 'SW_SECURE_DECODE';
                                }
                                return c;
                            });
                        }
                        return copy;
                    });
                    return original(keySystem, adjusted).catch(function() {
                        return original(keySystem, configs);
                    });
                } catch (_) {
                    return original(keySystem, configs);
                }
            };
        })();
    """.trimIndent()
}
