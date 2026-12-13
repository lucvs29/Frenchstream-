package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.ActivePanel
import com.example.ui.FloatingShowBarPill
import com.example.ui.LoadErrorOverlay
import com.example.ui.ShieldToastBanner
import com.example.ui.StreamBrowserViewModel
import com.example.ui.TvSideOverlayHost
import com.example.ui.TvTopBar
import com.example.ui.TvWebBrowserSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StreamTvTheme

class MainActivity : ComponentActivity() {

    private val viewModel: StreamBrowserViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StreamTvTheme {
                StreamTvAppScreen(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun StreamTvAppScreen(viewModel: StreamBrowserViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val sessionBlockedCount by viewModel.sessionBlockedCount.collectAsStateWithLifecycle()
    val popupBlockedCount by viewModel.popupBlockedCount.collectAsStateWithLifecycle()
    val recentBlockedEvents by viewModel.recentBlockedEvents.collectAsStateWithLifecycle()

    val webFocusRequester = remember { FocusRequester() }
    val toolbarFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        webFocusRequester.requestFocus()
    }

    // Return focus to WebView whenever overlays close
    LaunchedEffect(uiState.activePanel) {
        if (uiState.activePanel == ActivePanel.NONE) {
            webFocusRequester.requestFocus()
        }
    }

    BackHandler(
        enabled = uiState.activePanel != ActivePanel.NONE || uiState.canGoBack
    ) {
        when {
            uiState.activePanel != ActivePanel.NONE -> viewModel.closePanel()
            uiState.canGoBack -> viewModel.goBack()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        TvWebBrowserSurface(
            viewModel = viewModel,
            settings = settings,
            uiState = uiState,
            webFocusRequester = webFocusRequester,
            onMoveFocusToToolbar = { toolbarFocusRequester.requestFocus() },
            modifier = Modifier.fillMaxSize()
        )

        if (uiState.hasLoadError && uiState.activePanel == ActivePanel.NONE) {
            LoadErrorOverlay(
                currentUrl = uiState.currentUrl,
                errorMessage = uiState.loadErrorMessage,
                onRetry = { viewModel.reloadOrStop() },
                onEditMirror = { viewModel.openPanel(ActivePanel.BOOKMARKS) },
                modifier = Modifier.fillMaxSize()
            )
        }

        TvTopBar(
            uiState = uiState,
            settings = settings,
            sessionBlockedCount = sessionBlockedCount,
            toolbarFocusRequester = toolbarFocusRequester,
            onReturnToWeb = { webFocusRequester.requestFocus() },
            onBack = { viewModel.goBack() },
            onForward = { viewModel.goForward() },
            onReload = { viewModel.reloadOrStop() },
            onHome = { viewModel.goHome() },
            onOpenUrlBar = { viewModel.openPanel(ActivePanel.URL_BAR) },
            onOpenAdBlock = { viewModel.openPanel(ActivePanel.ADBLOCK) },
            onTogglePointerMode = { viewModel.togglePointerMode() },
            onOpenBookmarks = { viewModel.openPanel(ActivePanel.BOOKMARKS) },
            onOpenSettings = { viewModel.openPanel(ActivePanel.SETTINGS) },
            onHideToolbar = {
                viewModel.setToolbarVisible(false)
                webFocusRequester.requestFocus()
            },
            modifier = Modifier.align(Alignment.TopCenter)
        )

        FloatingShowBarPill(
            visible = !uiState.isToolbarVisible &&
                !uiState.isFullscreenVideo &&
                uiState.activePanel == ActivePanel.NONE,
            blockedCount = sessionBlockedCount,
            onShowBar = { viewModel.setToolbarVisible(true) },
            modifier = Modifier.align(Alignment.TopEnd)
        )

        ShieldToastBanner(
            message = uiState.shieldToastMessage,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 24.dp)
        )

        TvSideOverlayHost(
            uiState = uiState,
            settings = settings,
            sessionBlockedCount = sessionBlockedCount,
            popupBlockedCount = popupBlockedCount,
            recentBlockedEvents = recentBlockedEvents,
            viewModel = viewModel,
            onClosePanel = { viewModel.closePanel() }
        )
    }
}
