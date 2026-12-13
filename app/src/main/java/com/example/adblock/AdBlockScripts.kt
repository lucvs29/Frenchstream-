package com.example.adblock

/**
 * Cosmetic CSS & anti-popup / anti-overlay JavaScript injected into pages
 * when AdBlock cosmetic filtering is enabled.
 */
object AdBlockScripts {

    fun buildProtectionScript(): String {
        return """
            (function() {
                if (window.__streamTvShieldInstalled) return;
                window.__streamTvShieldInstalled = true;

                // 1. Neutralize window.open pop-unders and fake tab hijacks
                try {
                    window.open = function() {
                        console.log('[StreamTV Shield] Blocked window.open');
                        return null;
                    };
                } catch (e) {}

                // 2. Inject cosmetic CSS hiding common ad banners, popups & overlays
                try {
                    var css = `
                        ins.adsbygoogle,
                        .adsbygoogle,
                        [id^="div-gpt-ad"],
                        [class*="ad-banner"],
                        [class*="ads-container"],
                        [class*="ad-container"],
                        [class*="pub-banner"],
                        [id*="taboola"],
                        [class*="taboola"],
                        [id*="outbrain"],
                        [class*="outbrain"],
                        [id*="mgid"],
                        [class*="mgid"],
                        [class*="popunder"],
                        iframe[src*="doubleclick"],
                        iframe[src*="googlesyndication"],
                        iframe[src*="adsterra"],
                        iframe[src*="exoclick"],
                        iframe[src*="realsrv"],
                        iframe[src*="popads"],
                        iframe[src*="propeller"],
                        a[target="_blank"][rel*="nofollow"][href*="clk"],
                        a[target="_blank"][href*="realsrv"],
                        a[target="_blank"][href*="exoclick"] {
                            display: none !important;
                            visibility: hidden !important;
                            width: 0 !important;
                            height: 0 !important;
                            pointer-events: none !important;
                        }
                    `;
                    var style = document.getElementById('streamtv-adblock-css');
                    if (!style) {
                        style = document.createElement('style');
                        style.id = 'streamtv-adblock-css';
                        style.type = 'text/css';
                        style.appendChild(document.createTextNode(css));
                        (document.head || document.documentElement).appendChild(style);
                    }
                } catch (e) {}

                // 3. Remove invisible full-screen click-hijack overlays (common over video embeds)
                function sweepOverlays() {
                    try {
                        var vw = window.innerWidth || 1280;
                        var vh = window.innerHeight || 720;
                        var candidates = document.querySelectorAll('div, a, span');
                        for (var i = 0; i < candidates.length; i++) {
                            var el = candidates[i];
                            if (!el || el.tagName === 'VIDEO') continue;
                            var st = window.getComputedStyle(el);
                            if (st.position === 'fixed' || st.position === 'absolute') {
                                var z = parseInt(st.zIndex, 10);
                                if (!isNaN(z) && z >= 9999) {
                                    var rect = el.getBoundingClientRect();
                                    var coversScreen = rect.width >= vw * 0.85 && rect.height >= vh * 0.85;
                                    var hasVideo = el.querySelector && el.querySelector('video, iframe');
                                    var isTransparent = parseFloat(st.opacity) < 0.15 || st.backgroundColor === 'rgba(0, 0, 0, 0)' || st.backgroundColor === 'transparent';
                                    if (coversScreen && !hasVideo && isTransparent) {
                                        el.style.setProperty('display', 'none', 'important');
                                        el.style.setProperty('pointer-events', 'none', 'important');
                                    }
                                }
                            }
                        }
                    } catch (e) {}
                }

                // 4. Improve TV focus outline visibility for native D-pad navigation
                try {
                    var focusStyle = document.getElementById('streamtv-focus-css');
                    if (!focusStyle) {
                        focusStyle = document.createElement('style');
                        focusStyle.id = 'streamtv-focus-css';
                        focusStyle.type = 'text/css';
                        focusStyle.appendChild(document.createTextNode(`
                            *:focus {
                                outline: 3px solid #00E5A3 !important;
                                outline-offset: 2px !important;
                            }
                        `));
                        (document.head || document.documentElement).appendChild(focusStyle);
                    }
                } catch (e) {}

                sweepOverlays();
                setTimeout(sweepOverlays, 1200);
                setTimeout(sweepOverlays, 3000);
            })();
        """.trimIndent()
    }
}
