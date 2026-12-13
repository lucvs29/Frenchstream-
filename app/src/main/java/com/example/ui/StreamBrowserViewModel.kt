package com.example.ui

import android.app.Application
import android.webkit.WebView
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.adblock.AdBlockEngine
import com.example.adblock.BlockReason
import com.example.adblock.BlockedEvent
import com.example.data.BookmarkItem
import com.example.data.StreamPreferencesRepository
import com.example.data.StreamSettings
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference

enum class ActivePanel {
    NONE,
    ADBLOCK,
    BOOKMARKS,
    SETTINGS,
    URL_BAR
}

data class BrowserUiState(
    val currentUrl: String = StreamSettings.DEFAULT_HOME_URL,
    val pageTitle: String = "French-Stream",
    val isLoading: Boolean = true,
    val loadProgress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val hasLoadError: Boolean = false,
    val loadErrorMessage: String = "",
    val isToolbarVisible: Boolean = true,
    val isFullscreenVideo: Boolean = false,
    val activePanel: ActivePanel = ActivePanel.NONE,
    val shieldToastMessage: String? = null
)

class StreamBrowserViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = StreamPreferencesRepository(application.applicationContext)
    val adBlockEngine = AdBlockEngine()

    val settings: StateFlow<StreamSettings> = repository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = StreamSettings()
        )

    val sessionBlockedCount: StateFlow<Int> = adBlockEngine.sessionBlockedCount
    val popupBlockedCount: StateFlow<Int> = adBlockEngine.popupBlockedCount
    val recentBlockedEvents: StateFlow<List<BlockedEvent>> = adBlockEngine.recentBlockedEvents

    private val _uiState = MutableStateFlow(BrowserUiState())
    val uiState: StateFlow<BrowserUiState> = _uiState.asStateFlow()

    private var webViewRef: WeakReference<WebView>? = null
    private var toastClearJob: kotlinx.coroutines.Job? = null

    init {
        viewModelScope.launch {
            settings.collect { current ->
                adBlockEngine.isEnabled = current.adBlockEnabled
                adBlockEngine.strictPopupBlock = current.strictPopupBlock
                adBlockEngine.customBlockedDomains = current.customBlockedDomains
                adBlockEngine.whitelistedDomains = current.whitelistedDomains
                val extractedPrimary = AdBlockEngine.extractHost(current.homeUrl)
                if (extractedPrimary.isNotEmpty()) {
                    adBlockEngine.primaryHost = extractedPrimary
                }
            }
        }
    }

    fun attachWebView(webView: WebView) {
        webViewRef = WeakReference(webView)
    }

    fun loadUrl(rawUrl: String) {
        val normalized = StreamPreferencesRepository.normalizeUrl(rawUrl)
        _uiState.update {
            it.copy(
                currentUrl = normalized,
                hasLoadError = false,
                loadErrorMessage = "",
                activePanel = ActivePanel.NONE
            )
        }
        webViewRef?.get()?.loadUrl(normalized)
    }

    fun goHome() {
        loadUrl(settings.value.homeUrl)
    }

    fun goBack(): Boolean {
        val wv = webViewRef?.get() ?: return false
        return if (wv.canGoBack()) {
            wv.goBack()
            true
        } else {
            false
        }
    }

    fun goForward() {
        val wv = webViewRef?.get() ?: return
        if (wv.canGoForward()) {
            wv.goForward()
        }
    }

    fun reloadOrStop() {
        val wv = webViewRef?.get() ?: return
        if (_uiState.value.isLoading) {
            wv.stopLoading()
        } else {
            _uiState.update { it.copy(hasLoadError = false, loadErrorMessage = "") }
            wv.reload()
        }
    }

    fun scrollPageBy(deltaY: Int) {
        webViewRef?.get()?.scrollBy(0, deltaY)
    }

    fun updateNavigationState(
        url: String? = null,
        title: String? = null,
        isLoading: Boolean? = null,
        progress: Int? = null,
        canGoBack: Boolean? = null,
        canGoForward: Boolean? = null
    ) {
        _uiState.update { state ->
            state.copy(
                currentUrl = url ?: state.currentUrl,
                pageTitle = title?.takeIf { it.isNotBlank() } ?: state.pageTitle,
                isLoading = isLoading ?: state.isLoading,
                loadProgress = progress ?: state.loadProgress,
                canGoBack = canGoBack ?: state.canGoBack,
                canGoForward = canGoForward ?: state.canGoForward
            )
        }
    }

    fun onPageLoadError(description: String) {
        _uiState.update {
            it.copy(
                isLoading = false,
                hasLoadError = true,
                loadErrorMessage = description.ifBlank { "Unable to reach site" }
            )
        }
    }

    fun clearLoadError() {
        _uiState.update { it.copy(hasLoadError = false, loadErrorMessage = "") }
    }

    fun setToolbarVisible(visible: Boolean) {
        _uiState.update { it.copy(isToolbarVisible = visible) }
    }

    fun toggleToolbar() {
        _uiState.update { it.copy(isToolbarVisible = !it.isToolbarVisible) }
    }

    fun setFullscreenVideo(fullscreen: Boolean) {
        _uiState.update {
            it.copy(
                isFullscreenVideo = fullscreen,
                activePanel = if (fullscreen) ActivePanel.NONE else it.activePanel
            )
        }
    }

    fun openPanel(panel: ActivePanel) {
        _uiState.update {
            it.copy(
                activePanel = if (it.activePanel == panel) ActivePanel.NONE else panel,
                isToolbarVisible = true
            )
        }
    }

    fun closePanel() {
        _uiState.update { it.copy(activePanel = ActivePanel.NONE) }
    }

    fun onBlockedRequest(url: String, host: String, reason: BlockReason) {
        adBlockEngine.recordBlocked(url, host, reason)
        viewModelScope.launch {
            repository.incrementLifetimeBlocked(1L)
        }
        if (reason == BlockReason.POPUP_WINDOW || reason == BlockReason.REDIRECT_HIJACK) {
            val label = if (reason == BlockReason.POPUP_WINDOW) {
                "Popup blocked"
            } else {
                "Redirect blocked: $host"
            }
            showShieldToast(label)
        }
    }

    fun showShieldToast(message: String) {
        toastClearJob?.cancel()
        _uiState.update { it.copy(shieldToastMessage = message) }
        toastClearJob = viewModelScope.launch {
            delay(2400L)
            _uiState.update { it.copy(shieldToastMessage = null) }
        }
    }

    fun toggleAdBlock() {
        viewModelScope.launch {
            val next = !settings.value.adBlockEnabled
            repository.setAdBlockEnabled(next)
            showShieldToast(if (next) "AdBlock Shield ON" else "AdBlock Shield PAUSED")
            webViewRef?.get()?.reload()
        }
    }

    fun setStrictPopupBlock(enabled: Boolean) {
        viewModelScope.launch { repository.setStrictPopupBlock(enabled) }
    }

    fun setCosmeticFilterEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setCosmeticFilterEnabled(enabled)
            webViewRef?.get()?.reload()
        }
    }

    fun toggleDesktopMode() {
        viewModelScope.launch {
            val next = !settings.value.desktopMode
            repository.setDesktopMode(next)
            webViewRef?.get()?.let { wv ->
                wv.settings.userAgentString = if (next) DESKTOP_TV_USER_AGENT else null
                wv.settings.useWideViewPort = next
                wv.settings.loadWithOverviewMode = next
                wv.reload()
            }
            showShieldToast(if (next) "TV Desktop Mode ON" else "Mobile View ON")
        }
    }

    fun togglePointerMode() {
        viewModelScope.launch {
            val next = !settings.value.pointerMode
            repository.setPointerMode(next)
            showShieldToast(if (next) "D-Pad Pointer Mode" else "D-Pad Scroll Mode")
        }
    }

    fun setCursorSpeed(speed: Float) {
        viewModelScope.launch { repository.setCursorSpeed(speed) }
    }

    fun updateHomeUrl(url: String) {
        viewModelScope.launch {
            repository.setHomeUrl(url)
            loadUrl(url)
        }
    }

    fun addCustomBlockedDomain(domain: String) {
        viewModelScope.launch {
            repository.addCustomBlockedDomain(domain)
            showShieldToast("Blocked $domain")
        }
    }

    fun removeCustomBlockedDomain(domain: String) {
        viewModelScope.launch { repository.removeCustomBlockedDomain(domain) }
    }

    fun addWhitelistedDomain(domain: String) {
        viewModelScope.launch {
            repository.addWhitelistedDomain(domain)
            showShieldToast("Allowed $domain")
        }
    }

    fun removeWhitelistedDomain(domain: String) {
        viewModelScope.launch { repository.removeWhitelistedDomain(domain) }
    }

    fun bookmarkCurrentPage() {
        val state = _uiState.value
        viewModelScope.launch {
            repository.addBookmark(state.pageTitle, state.currentUrl)
            showShieldToast("Saved to Bookmarks")
        }
    }

    fun removeBookmark(bookmark: BookmarkItem) {
        viewModelScope.launch { repository.removeBookmark(bookmark) }
    }

    fun clearWebCache() {
        webViewRef?.get()?.clearCache(true)
        showShieldToast("Browser cache cleared")
    }

    fun resetSessionStats() {
        adBlockEngine.resetSessionStats()
    }

    companion object {
        const val DESKTOP_TV_USER_AGENT =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    }
}
