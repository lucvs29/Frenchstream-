package com.example

import com.example.adblock.AdBlockEngine
import com.example.adblock.BlockReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdBlockEngineTest {

    @Test
    fun `allows primary french-stream pages and hls video streams`() {
        val engine = AdBlockEngine()
        assertFalse(engine.evaluateRequest("https://www.french-stream.net/films/", isMainFrame = true).shouldBlock)
        assertFalse(engine.evaluateRequest("https://cdn.streamhost.example/hls/master.m3u8").shouldBlock)
        assertFalse(engine.evaluateRequest("https://cdn.streamhost.example/seg-12.ts").shouldBlock)
    }

    @Test
    fun `blocks known ad networks, popunders, and url patterns`() {
        val engine = AdBlockEngine()
        val adHost = engine.evaluateRequest("https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js")
        assertTrue(adHost.shouldBlock)
        assertEquals(BlockReason.AD_HOST, adHost.reason)

        val popHost = engine.evaluateRequest("https://c1.popads.net/pop.js")
        assertTrue(popHost.shouldBlock)

        val patternMatch = engine.evaluateRequest("https://randomcdn.example/scripts/popunder.js")
        assertTrue(patternMatch.shouldBlock)
        assertEquals(BlockReason.AD_URL_PATTERN, patternMatch.reason)
    }

    @Test
    fun `respects whitelist and custom block rules`() {
        val engine = AdBlockEngine()
        engine.whitelistedDomains = setOf("popads.net")
        assertFalse(engine.evaluateRequest("https://c1.popads.net/pop.js").shouldBlock)

        engine.customBlockedDomains = setOf("annoying-overlay.example")
        val customDecision = engine.evaluateRequest("https://sub.annoying-overlay.example/script.js")
        assertTrue(customDecision.shouldBlock)
        assertEquals(BlockReason.CUSTOM_RULE, customDecision.reason)
    }

    @Test
    fun `blocks intent scheme and suspicious redirects during navigation`() {
        val engine = AdBlockEngine()
        val intentNav = engine.shouldBlockNavigation("intent://promo#Intent;end", "www.french-stream.net")
        assertTrue(intentNav.shouldBlock)
        assertEquals(BlockReason.REDIRECT_HIJACK, intentNav.reason)

        val casinoRedirect = engine.shouldBlockNavigation("https://bet365.com/offer", "www.french-stream.net")
        assertTrue(casinoRedirect.shouldBlock)
    }
}
