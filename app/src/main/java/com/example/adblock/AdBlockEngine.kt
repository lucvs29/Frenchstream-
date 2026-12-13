package com.example.adblock

import kotlinx.coroutines.flow.MutableStateFlow
import java.net.URI
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class BlockReason {
    AD_HOST,
    AD_URL_PATTERN,
    POPUP_WINDOW,
    REDIRECT_HIJACK,
    CUSTOM_RULE
}

data class BlockedEvent(
    val id: Long,
    val url: String,
    val host: String,
    val reason: BlockReason,
    val timestampMillis: Long
)

data class AdBlockDecision(
    val shouldBlock: Boolean,
    val host: String,
    val reason: BlockReason? = null
)

class AdBlockEngine {

    @Volatile
    var isEnabled: Boolean = true

    @Volatile
    var strictPopupBlock: Boolean = true

    @Volatile
    var customBlockedDomains: Set<String> = emptySet()

    @Volatile
    var whitelistedDomains: Set<String> = emptySet()

    @Volatile
    var primaryHost: String = "french-stream.net"

    private val _sessionBlockedCount = MutableStateFlow(0)
    val sessionBlockedCount: StateFlow<Int> = _sessionBlockedCount.asStateFlow()

    private val _popupBlockedCount = MutableStateFlow(0)
    val popupBlockedCount: StateFlow<Int> = _popupBlockedCount.asStateFlow()

    private val _recentBlockedEvents = MutableStateFlow<List<BlockedEvent>>(emptyList())
    val recentBlockedEvents: StateFlow<List<BlockedEvent>> = _recentBlockedEvents.asStateFlow()

    private var eventSeq = 0L

    fun evaluateRequest(url: String, isMainFrame: Boolean = false): AdBlockDecision {
        if (!isEnabled) return AdBlockDecision(shouldBlock = false, host = extractHost(url))

        val lowerUrl = url.lowercase()
        val host = extractHost(lowerUrl)
        if (host.isEmpty()) return AdBlockDecision(shouldBlock = false, host = "")

        // Never block data/blob/about URLs used by legitimate players
        if (lowerUrl.startsWith("data:") || lowerUrl.startsWith("blob:") || lowerUrl.startsWith("about:")) {
            return AdBlockDecision(shouldBlock = false, host = host)
        }

        // Respect user whitelist
        if (matchesDomainSet(host, whitelistedDomains)) {
            return AdBlockDecision(shouldBlock = false, host = host)
        }

        // Check user custom blocklist first (even on primary host if manually added)
        if (matchesDomainSet(host, customBlockedDomains)) {
            return AdBlockDecision(shouldBlock = true, host = host, reason = BlockReason.CUSTOM_RULE)
        }

        val isPrimarySite = isSameSiteOrSubdomain(host, primaryHost)

        // Allow direct video streams & subtitles unless their host is explicitly on the ad blocklist
        val extension = extractExtension(lowerUrl)
        if (extension in AdBlockRules.safeMediaExtensions && !matchesDomainSet(host, AdBlockRules.blockedHosts)) {
            return AdBlockDecision(shouldBlock = false, host = host)
        }

        // Host blocklist check
        if (matchesDomainSet(host, AdBlockRules.blockedHosts)) {
            val reason = if (isMainFrame) BlockReason.REDIRECT_HIJACK else BlockReason.AD_HOST
            return AdBlockDecision(shouldBlock = true, host = host, reason = reason)
        }

        // Keyword pattern check (skip main frame on primary site so legitimate movie pages never break)
        if (!(isMainFrame && isPrimarySite)) {
            for (keyword in AdBlockRules.blockedUrlKeywords) {
                if (lowerUrl.contains(keyword)) {
                    return AdBlockDecision(shouldBlock = true, host = host, reason = BlockReason.AD_URL_PATTERN)
                }
            }
        }

        return AdBlockDecision(shouldBlock = false, host = host)
    }

    fun shouldBlockNavigation(url: String, currentPageHost: String): AdBlockDecision {
        val lowerUrl = url.lowercase().trim()
        val scheme = extractScheme(lowerUrl)
        if (scheme in AdBlockRules.blockedSchemes) {
            return AdBlockDecision(
                shouldBlock = true,
                host = scheme,
                reason = BlockReason.REDIRECT_HIJACK
            )
        }

        val decision = evaluateRequest(url, isMainFrame = true)
        if (decision.shouldBlock) return decision

        // Strict popup redirect protection: block sudden top-level redirects to unfamiliar third-party ad/shortener domains
        if (strictPopupBlock && isEnabled) {
            val host = decision.host
            if (host.isNotEmpty() &&
                !isSameSiteOrSubdomain(host, primaryHost) &&
                !isSameSiteOrSubdomain(host, currentPageHost) &&
                isSuspiciousRedirectHost(host)
            ) {
                return AdBlockDecision(
                    shouldBlock = true,
                    host = host,
                    reason = BlockReason.REDIRECT_HIJACK
                )
            }
        }

        return AdBlockDecision(shouldBlock = false, host = decision.host)
    }

    fun recordBlocked(url: String, host: String, reason: BlockReason) {
        val id = synchronized(this) { ++eventSeq }
        val event = BlockedEvent(
            id = id,
            url = url,
            host = host.ifBlank { extractHost(url) }.ifBlank { "popup" },
            reason = reason,
            timestampMillis = System.currentTimeMillis()
        )
        _sessionBlockedCount.update { it + 1 }
        if (reason == BlockReason.POPUP_WINDOW || reason == BlockReason.REDIRECT_HIJACK) {
            _popupBlockedCount.update { it + 1 }
        }
        _recentBlockedEvents.update { existing ->
            (listOf(event) + existing).take(40)
        }
    }

    fun resetSessionStats() {
        _sessionBlockedCount.value = 0
        _popupBlockedCount.value = 0
        _recentBlockedEvents.value = emptyList()
    }

    private fun matchesDomainSet(host: String, domains: Set<String>): Boolean {
        if (domains.isEmpty() || host.isEmpty()) return false
        if (host in domains) return true
        var idx = host.indexOf('.')
        while (idx != -1 && idx + 1 < host.length) {
            val parent = host.substring(idx + 1)
            if (parent in domains) return true
            idx = host.indexOf('.', idx + 1)
        }
        return false
    }

    private fun isSameSiteOrSubdomain(host: String, target: String): Boolean {
        val cleanTarget = target.removePrefix("www.").lowercase()
        val cleanHost = host.removePrefix("www.").lowercase()
        if (cleanTarget.isEmpty() || cleanHost.isEmpty()) return false
        return cleanHost == cleanTarget || cleanHost.endsWith(".$cleanTarget")
    }

    private fun isSuspiciousRedirectHost(host: String): Boolean {
        val suspiciousHints = listOf(
            "adf.ly", "bc.vc", "ouo.io", "ouo.press", "linkvertise", "exe.io",
            "clk.", "track.", "redir.", "go.", "promo.", "casino", "bet", "ads."
        )
        return suspiciousHints.any { host.contains(it) }
    }

    companion object {
        fun extractHost(url: String): String {
            val trimmed = url.trim()
            if (trimmed.isEmpty()) return ""
            val uriHost = runCatching { URI(trimmed).host }.getOrNull()
            if (!uriHost.isNullOrBlank()) {
                return uriHost.lowercase().trim()
            }
            val afterScheme = trimmed.substringAfter("://", missingDelimiterValue = trimmed)
            return afterScheme
                .substringBefore('/')
                .substringBefore('?')
                .substringBefore('#')
                .substringBefore(':')
                .lowercase()
                .trim()
        }

        private fun extractScheme(lowerUrl: String): String {
            val uriScheme = runCatching { URI(lowerUrl).scheme }.getOrNull()
            if (!uriScheme.isNullOrBlank()) return uriScheme
            val colonIdx = lowerUrl.indexOf(':')
            return if (colonIdx > 0) lowerUrl.substring(0, colonIdx) else ""
        }

        private fun extractExtension(lowerUrl: String): String {
            val withoutQuery = lowerUrl.substringBefore('?').substringBefore('#')
            val lastSlash = withoutQuery.lastIndexOf('/')
            val fileName = if (lastSlash >= 0) withoutQuery.substring(lastSlash + 1) else withoutQuery
            val dotIdx = fileName.lastIndexOf('.')
            return if (dotIdx >= 0 && dotIdx + 1 < fileName.length) {
                fileName.substring(dotIdx + 1)
            } else {
                ""
            }
        }
    }
}
