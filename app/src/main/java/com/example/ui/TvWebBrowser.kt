package com.example.ui

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Message
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.adblock.AdBlockEngine
import com.example.adblock.AdBlockScripts
import com.example.adblock.BlockReason
import com.example.data.StreamSettings
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.ShieldEmerald
import java.io.ByteArrayInputStream

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun TvWebBrowserSurface(
    viewModel: StreamBrowserViewModel,
    settings: StreamSettings,
    uiState: BrowserUiState,
    webFocusRequester: FocusRequester,
    onMoveFocusToToolbar: () -> Unit,
    modifier: Modifier = Modifier
) {
    var webViewInstance by remember { mutableStateOf<WebView?>(null) }
    var customVideoView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    var hasWebFocus by remember { mutableStateOf(true) }

    // Virtual TV pointer state (in pixels inside the WebView box)
    var cursorX by remember { mutableFloatStateOf(400f) }
    var cursorY by remember { mutableFloatStateOf(260f) }
    var cursorInitialized by remember { mutableStateOf(false) }
    var lastDpadMoveTime by remember { mutableLongStateOf(0L) }
    var dpadRepeatStreak by remember { mutableStateOf(0) }
    var showCursorVisual by remember { mutableStateOf(true) }
    var containerWidthPx by remember { mutableFloatStateOf(1280f) }
    var containerHeightPx by remember { mutableFloatStateOf(720f) }

    val density = LocalDensity.current

    fun exitFullscreenVideo() {
        customViewCallback?.onCustomViewHidden()
        customViewCallback = null
        customVideoView = null
        viewModel.setFullscreenVideo(false)
    }

    // Keep latest settings accessible inside WebView callbacks without recreating WebView
    val latestSettings = remember { mutableStateOf(settings) }
    LaunchedEffect(settings) {
        latestSettings.value = settings
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewInstance?.apply {
                stopLoading()
                destroy()
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .focusRequester(webFocusRequester)
            .onFocusChanged { hasWebFocus = it.hasFocus }
            .focusable(enabled = uiState.activePanel == ActivePanel.NONE)
            .onPreviewKeyEvent { keyEvent ->
                if (uiState.activePanel != ActivePanel.NONE) return@onPreviewKeyEvent false
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false

                val nativeCode = keyEvent.nativeKeyEvent.keyCode
                val wv = webViewInstance ?: return@onPreviewKeyEvent false

                // If fullscreen HTML5 video is active, forward Back to exit fullscreen
                if (customVideoView != null) {
                    if (nativeCode == KeyEvent.KEYCODE_BACK) {
                        exitFullscreenVideo()
                        return@onPreviewKeyEvent true
                    }
                    if (nativeCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                        nativeCode == KeyEvent.KEYCODE_ENTER ||
                        nativeCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
                    ) {
                        val cx = wv.width / 2f
                        val cy = wv.height / 2f
                        simulateTouchClick(customVideoView ?: wv, cx, cy)
                        return@onPreviewKeyEvent true
                    }
                    return@onPreviewKeyEvent false
                }

                // Menu / Info / Yellow remote keys toggle the TV Top Bar
                if (nativeCode == KeyEvent.KEYCODE_MENU ||
                    nativeCode == KeyEvent.KEYCODE_INFO ||
                    nativeCode == KeyEvent.KEYCODE_PROG_YELLOW
                ) {
                    viewModel.toggleToolbar()
                    return@onPreviewKeyEvent true
                }

                // Channel / Page keys for fast scrolling on TV remotes
                if (nativeCode == KeyEvent.KEYCODE_CHANNEL_UP || nativeCode == KeyEvent.KEYCODE_PAGE_UP) {
                    wv.scrollBy(0, -(wv.height * 0.65f).toInt())
                    return@onPreviewKeyEvent true
                }
                if (nativeCode == KeyEvent.KEYCODE_CHANNEL_DOWN || nativeCode == KeyEvent.KEYCODE_PAGE_DOWN) {
                    wv.scrollBy(0, (wv.height * 0.65f).toInt())
                    return@onPreviewKeyEvent true
                }

                val isPointer = latestSettings.value.pointerMode
                val boxWidthPx = containerWidthPx.coerceAtLeast(320f)
                val boxHeightPx = containerHeightPx.coerceAtLeast(240f)

                if (!isPointer) {
                    when (nativeCode) {
                        KeyEvent.KEYCODE_DPAD_UP -> {
                            if (wv.scrollY <= 8) {
                                viewModel.setToolbarVisible(true)
                                onMoveFocusToToolbar()
                            } else {
                                wv.scrollBy(0, -180)
                            }
                            return@onPreviewKeyEvent true
                        }
                        KeyEvent.KEYCODE_DPAD_DOWN -> {
                            wv.scrollBy(0, 180)
                            return@onPreviewKeyEvent true
                        }
                        KeyEvent.KEYCODE_DPAD_LEFT -> {
                            wv.scrollBy(-140, 0)
                            return@onPreviewKeyEvent true
                        }
                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            wv.scrollBy(140, 0)
                            return@onPreviewKeyEvent true
                        }
                        else -> return@onPreviewKeyEvent false
                    }
                }

                // Virtual TV Mouse Pointer Mode
                val now = SystemClock.uptimeMillis()
                if (now - lastDpadMoveTime < 160L) {
                    dpadRepeatStreak = (dpadRepeatStreak + 1).coerceAtMost(12)
                } else {
                    dpadRepeatStreak = 0
                }
                lastDpadMoveTime = now

                val baseStep = 22f * latestSettings.value.cursorSpeed
                val accelStep = baseStep + (dpadRepeatStreak * 5.5f * latestSettings.value.cursorSpeed)
                val edgeMargin = 48f

                when (nativeCode) {
                    KeyEvent.KEYCODE_DPAD_UP -> {
                        showCursorVisual = true
                        if (cursorY <= 18f) {
                            if (wv.scrollY > 4) {
                                wv.scrollBy(0, -180)
                            } else {
                                viewModel.setToolbarVisible(true)
                                onMoveFocusToToolbar()
                            }
                        } else {
                            cursorY = (cursorY - accelStep).coerceIn(8f, boxHeightPx - 8f)
                            if (cursorY < edgeMargin && wv.scrollY > 0) {
                                wv.scrollBy(0, -140)
                            }
                        }
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                        showCursorVisual = true
                        cursorY = (cursorY + accelStep).coerceIn(8f, boxHeightPx - 8f)
                        if (cursorY > boxHeightPx - edgeMargin) {
                            wv.scrollBy(0, 160)
                        }
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                        showCursorVisual = true
                        cursorX = (cursorX - accelStep).coerceIn(8f, boxWidthPx - 8f)
                        if (cursorX < edgeMargin && wv.scrollX > 0) {
                            wv.scrollBy(-120, 0)
                        }
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        showCursorVisual = true
                        cursorX = (cursorX + accelStep).coerceIn(8f, boxWidthPx - 8f)
                        if (cursorX > boxWidthPx - edgeMargin) {
                            wv.scrollBy(120, 0)
                        }
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_CENTER,
                    KeyEvent.KEYCODE_ENTER,
                    KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                        showCursorVisual = true
                        simulateTouchClick(wv, cursorX, cursorY)
                        true
                    }
                    else -> false
                }
            }
    ) {
        val boxWidthPx = with(density) { maxWidth.toPx() }
        val boxHeightPx = with(density) { maxHeight.toPx() }

        LaunchedEffect(boxWidthPx, boxHeightPx) {
            if (boxWidthPx > 0f && boxHeightPx > 0f) {
                containerWidthPx = boxWidthPx
                containerHeightPx = boxHeightPx
                if (!cursorInitialized) {
                    cursorX = boxWidthPx * 0.5f
                    cursorY = boxHeightPx * 0.42f
                    cursorInitialized = true
                }
            }
        }

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                WebView(context).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    isFocusable = false
                    isFocusableInTouchMode = false
                    setBackgroundColor(android.graphics.Color.parseColor("#0B0D14"))

                    val cookieManager = CookieManager.getInstance()
                    cookieManager.setAcceptCookie(true)
                    cookieManager.setAcceptThirdPartyCookies(this, true)

                    with(this.settings) {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        databaseEnabled = true
                        mediaPlaybackRequiresUserGesture = false
                        javaScriptCanOpenWindowsAutomatically = false
                        setSupportMultipleWindows(true)
                        loadWithOverviewMode = latestSettings.value.desktopMode
                        useWideViewPort = latestSettings.value.desktopMode
                        builtInZoomControls = true
                        displayZoomControls = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        cacheMode = WebSettings.LOAD_DEFAULT
                        userAgentString = if (latestSettings.value.desktopMode) {
                            StreamBrowserViewModel.DESKTOP_TV_USER_AGENT
                        } else {
                            null
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            val reqUrl = request?.url?.toString() ?: return null
                            val decision = viewModel.adBlockEngine.evaluateRequest(
                                url = reqUrl,
                                isMainFrame = request.isForMainFrame
                            )
                            if (decision.shouldBlock && decision.reason != null) {
                                viewModel.onBlockedRequest(reqUrl, decision.host, decision.reason)
                                return WebResourceResponse(
                                    "text/plain",
                                    "utf-8",
                                    ByteArrayInputStream(ByteArray(0))
                                )
                            }
                            return super.shouldInterceptRequest(view, request)
                        }

                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val nextUrl = request?.url?.toString() ?: return false
                            val currentHost = AdBlockEngine.extractHost(view?.url ?: uiState.currentUrl)
                            val decision = viewModel.adBlockEngine.shouldBlockNavigation(nextUrl, currentHost)
                            if (decision.shouldBlock && decision.reason != null) {
                                viewModel.onBlockedRequest(nextUrl, decision.host, decision.reason)
                                return true
                            }
                            return false
                        }

                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            super.onPageStarted(view, url, favicon)
                            viewModel.clearLoadError()
                            viewModel.updateNavigationState(
                                url = url,
                                isLoading = true,
                                progress = 10,
                                canGoBack = view?.canGoBack() ?: false,
                                canGoForward = view?.canGoForward() ?: false
                            )
                            if (latestSettings.value.adBlockEnabled && latestSettings.value.cosmeticFilterEnabled) {
                                view?.evaluateJavascript(AdBlockScripts.buildProtectionScript(), null)
                            }
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            viewModel.updateNavigationState(
                                url = url,
                                title = view?.title,
                                isLoading = false,
                                progress = 100,
                                canGoBack = view?.canGoBack() ?: false,
                                canGoForward = view?.canGoForward() ?: false
                            )
                            if (latestSettings.value.adBlockEnabled && latestSettings.value.cosmeticFilterEnabled) {
                                view?.evaluateJavascript(AdBlockScripts.buildProtectionScript(), null)
                            }
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?
                        ) {
                            super.onReceivedError(view, request, error)
                            if (request?.isForMainFrame == true) {
                                viewModel.onPageLoadError(
                                    error?.description?.toString() ?: "Connection error"
                                )
                            }
                        }
                    }

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            viewModel.updateNavigationState(
                                progress = newProgress,
                                isLoading = newProgress < 100,
                                canGoBack = view?.canGoBack() ?: false,
                                canGoForward = view?.canGoForward() ?: false
                            )
                        }

                        override fun onReceivedTitle(view: WebView?, title: String?) {
                            viewModel.updateNavigationState(title = title)
                        }

                        override fun onCreateWindow(
                            view: WebView?,
                            isDialog: Boolean,
                            isUserGesture: Boolean,
                            resultMsg: Message?
                        ): Boolean {
                            val currentSettings = latestSettings.value
                            if (currentSettings.adBlockEnabled && currentSettings.strictPopupBlock) {
                                val targetUrl = view?.hitTestResult?.extra ?: "popup://blocked"
                                viewModel.onBlockedRequest(
                                    url = targetUrl,
                                    host = AdBlockEngine.extractHost(targetUrl).ifBlank { "popup" },
                                    reason = BlockReason.POPUP_WINDOW
                                )
                                return false
                            }
                            return false
                        }

                        override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                            if (view == null) return
                            customViewCallback?.onCustomViewHidden()
                            customVideoView = view
                            customViewCallback = callback
                            viewModel.setFullscreenVideo(true)
                        }

                        override fun onHideCustomView() {
                            customViewCallback = null
                            customVideoView = null
                            viewModel.setFullscreenVideo(false)
                        }
                    }

                    webViewInstance = this
                    viewModel.attachWebView(this)
                    loadUrl(latestSettings.value.homeUrl)
                }
            }
        )

        // Fullscreen HTML5 Video overlay container
        if (customVideoView != null) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        setBackgroundColor(android.graphics.Color.BLACK)
                    }
                },
                update = { container ->
                    val video = customVideoView
                    if (video != null && video.parent !== container) {
                        (video.parent as? ViewGroup)?.removeView(video)
                        container.removeAllViews()
                        container.addView(
                            video,
                            FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        )
                    }
                }
            )
        }

        // Virtual TV D-Pad Cursor Overlay
        AnimatedVisibility(
            visible = settings.pointerMode &&
                hasWebFocus &&
                showCursorVisual &&
                customVideoView == null &&
                uiState.activePanel == ActivePanel.NONE &&
                !uiState.hasLoadError,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val pos = Offset(
                    x = cursorX.coerceIn(8f, size.width - 8f),
                    y = cursorY.coerceIn(8f, size.height - 8f)
                )
                val pointerSize = 24.dp.toPx()

                // Soft glowing halo for visibility across dark & bright video posters
                drawCircle(
                    color = ShieldEmerald.copy(alpha = 0.25f),
                    radius = 18.dp.toPx(),
                    center = pos
                )

                val arrowPath = Path().apply {
                    moveTo(pos.x, pos.y)
                    lineTo(pos.x + pointerSize * 0.72f, pos.y + pointerSize * 0.56f)
                    lineTo(pos.x + pointerSize * 0.34f, pos.y + pointerSize * 0.62f)
                    lineTo(pos.x + pointerSize * 0.52f, pos.y + pointerSize * 0.98f)
                    lineTo(pos.x + pointerSize * 0.34f, pos.y + pointerSize * 1.05f)
                    lineTo(pos.x + pointerSize * 0.16f, pos.y + pointerSize * 0.68f)
                    lineTo(pos.x, pos.y + pointerSize * 0.92f)
                    close()
                }

                // Dark shadow outline
                drawPath(
                    path = arrowPath,
                    color = Color(0xCC0B0D14),
                    style = Stroke(width = 4.dp.toPx())
                )
                // Crisp white pointer fill
                drawPath(
                    path = arrowPath,
                    color = Color.White
                )
                // Emerald/Crimson tip dot
                drawCircle(
                    color = CinemaCrimson,
                    radius = 3.dp.toPx(),
                    center = pos
                )
            }
        }
    }
}

private fun simulateTouchClick(targetView: View, x: Float, y: Float) {
    val downTime = SystemClock.uptimeMillis()
    val downEvent = MotionEvent.obtain(
        downTime,
        downTime,
        MotionEvent.ACTION_DOWN,
        x,
        y,
        0
    ).apply {
        source = InputDevice.SOURCE_TOUCHSCREEN
    }
    val upEvent = MotionEvent.obtain(
        downTime,
        downTime + 45L,
        MotionEvent.ACTION_UP,
        x,
        y,
        0
    ).apply {
        source = InputDevice.SOURCE_TOUCHSCREEN
    }
    targetView.dispatchTouchEvent(downEvent)
    targetView.dispatchTouchEvent(upEvent)
    downEvent.recycle()
    upEvent.recycle()
}
