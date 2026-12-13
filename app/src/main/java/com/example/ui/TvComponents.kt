package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.StreamSettings
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.ShieldEmerald
import com.example.ui.theme.ShieldEmeraldDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun TvIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = false,
    accentColor: Color = ShieldEmerald,
    testTag: String
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.08f else 1.0f,
        animationSpec = spring(),
        label = "tvBtnScale"
    )

    val containerColor = when {
        isFocused -> accentColor.copy(alpha = 0.24f)
        active -> accentColor.copy(alpha = 0.16f)
        else -> ObsidianSurfaceVariant.copy(alpha = 0.72f)
    }

    val borderColor = when {
        isFocused -> accentColor
        active -> accentColor.copy(alpha = 0.5f)
        else -> ObsidianOutline.copy(alpha = 0.6f)
    }

    val iconTint = when {
        !enabled -> TextMuted.copy(alpha = 0.4f)
        isFocused -> Color.White
        active -> accentColor
        else -> TextPrimary
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(if (isFocused) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .scale(scale)
            .onFocusChanged { isFocused = it.hasFocus }
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun TvTopBar(
    uiState: BrowserUiState,
    settings: StreamSettings,
    sessionBlockedCount: Int,
    toolbarFocusRequester: FocusRequester,
    onReturnToWeb: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
    onHome: () -> Unit,
    onOpenUrlBar: () -> Unit,
    onOpenAdBlock: () -> Unit,
    onTogglePointerMode: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenSettings: () -> Unit,
    onHideToolbar: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = uiState.isToolbarVisible && !uiState.isFullscreenVideo,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown &&
                        event.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_DPAD_DOWN &&
                        uiState.activePanel == ActivePanel.NONE
                    ) {
                        onReturnToWeb()
                        true
                    } else {
                        false
                    }
                }
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianSurface.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, ObsidianOutline),
                tonalElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        // Brand Pill
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            CinemaCrimson.copy(alpha = 0.25f),
                                            ShieldEmerald.copy(alpha = 0.14f)
                                        )
                                    )
                                )
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = CinemaCrimson,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "StreamTV",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                        }

                        TvIconButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            enabled = uiState.canGoBack,
                            onClick = onBack,
                            testTag = "back_button"
                        )

                        TvIconButton(
                            icon = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = stringResource(R.string.cd_forward),
                            enabled = uiState.canGoForward,
                            onClick = onForward,
                            testTag = "forward_button"
                        )

                        TvIconButton(
                            icon = if (uiState.isLoading) Icons.Filled.Close else Icons.Filled.Refresh,
                            contentDescription = if (uiState.isLoading) {
                                stringResource(R.string.cd_stop)
                            } else {
                                stringResource(R.string.cd_reload)
                            },
                            onClick = onReload,
                            testTag = "reload_button"
                        )

                        TvIconButton(
                            icon = Icons.Filled.Home,
                            contentDescription = stringResource(R.string.cd_home),
                            onClick = onHome,
                            accentColor = CinemaCrimson,
                            modifier = Modifier.focusRequester(toolbarFocusRequester),
                            testTag = "home_button"
                        )

                        // Interactive URL / Search Bar Pill
                        UrlDisplayPill(
                            url = uiState.currentUrl,
                            onClick = onOpenUrlBar,
                            modifier = Modifier.width(240.dp)
                        )

                        // AdBlock Shield Pill with Live Count
                        AdBlockShieldButton(
                            enabled = settings.adBlockEnabled,
                            blockedCount = sessionBlockedCount,
                            active = uiState.activePanel == ActivePanel.ADBLOCK,
                            onClick = onOpenAdBlock
                        )

                        // Pointer / Scroll Mode Toggle
                        TvModeChip(
                            icon = if (settings.pointerMode) Icons.Filled.Mouse else Icons.Filled.OpenWith,
                            label = if (settings.pointerMode) "Pointer" else "Scroll",
                            active = settings.pointerMode,
                            onClick = onTogglePointerMode,
                            testTag = "cursor_mode_button"
                        )

                        TvIconButton(
                            icon = Icons.Filled.Bookmarks,
                            contentDescription = stringResource(R.string.cd_bookmarks),
                            active = uiState.activePanel == ActivePanel.BOOKMARKS,
                            onClick = onOpenBookmarks,
                            testTag = "bookmarks_button"
                        )

                        TvIconButton(
                            icon = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.cd_settings),
                            active = uiState.activePanel == ActivePanel.SETTINGS,
                            onClick = onOpenSettings,
                            testTag = "settings_button"
                        )

                        TvIconButton(
                            icon = Icons.Filled.VisibilityOff,
                            contentDescription = stringResource(R.string.cd_hide_toolbar),
                            onClick = onHideToolbar,
                            accentColor = TextSecondary,
                            testTag = "hide_toolbar_button"
                        )
                    }

                    if (uiState.isLoading) {
                        LinearProgressIndicator(
                            progress = { (uiState.loadProgress / 100f).coerceIn(0.05f, 1f) },
                            color = ShieldEmerald,
                            trackColor = ObsidianSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UrlDisplayPill(
    url: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (isFocused) ObsidianSurfaceVariant else ObsidianBg.copy(alpha = 0.85f),
        border = BorderStroke(
            width = if (isFocused) 2.dp else 1.dp,
            color = if (isFocused) ShieldEmerald else ObsidianOutline
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .onFocusChanged { isFocused = it.hasFocus }
            .testTag("url_bar_button")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = url.removePrefix("https://").removePrefix("http://"),
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AdBlockShieldButton(
    enabled: Boolean,
    blockedCount: Int,
    active: Boolean,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.06f else 1.0f,
        animationSpec = spring(),
        label = "shieldScale"
    )
    val accent = if (enabled) ShieldEmerald else AmberWarning

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = when {
            isFocused -> accent.copy(alpha = 0.28f)
            active -> accent.copy(alpha = 0.22f)
            enabled -> ShieldEmeraldDark.copy(alpha = 0.7f)
            else -> ObsidianSurfaceVariant
        },
        border = BorderStroke(if (isFocused) 2.dp else 1.dp, accent.copy(alpha = if (isFocused) 1f else 0.6f)),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .scale(scale)
            .onFocusChanged { isFocused = it.hasFocus }
            .testTag("adblock_button")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = if (enabled) Icons.Filled.Shield else Icons.Outlined.Shield,
                contentDescription = stringResource(R.string.cd_adblock),
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (enabled) "$blockedCount blocked" else "Paused",
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TvModeChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    var isFocused by remember { mutableStateOf(false) }
    val borderColor = when {
        isFocused -> ShieldEmerald
        active -> CinemaCrimson.copy(alpha = 0.65f)
        else -> ObsidianOutline
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (isFocused) ShieldEmerald.copy(alpha = 0.2f) else ObsidianSurfaceVariant.copy(alpha = 0.8f),
        border = BorderStroke(if (isFocused) 2.dp else 1.dp, borderColor),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .onFocusChanged { isFocused = it.hasFocus }
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = stringResource(R.string.cd_cursor_mode),
                tint = if (active) ShieldEmerald else TextSecondary,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
fun FloatingShowBarPill(
    visible: Boolean,
    blockedCount: Int,
    onShowBar: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Surface(
            onClick = onShowBar,
            shape = CircleShape,
            color = ObsidianSurface.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, ShieldEmerald.copy(alpha = 0.6f)),
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(12.dp)
                .minimumInteractiveComponentSize()
                .testTag("show_toolbar_pill")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = stringResource(R.string.cd_show_toolbar),
                    tint = ShieldEmerald,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "$blockedCount • Menu",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun ShieldToastBanner(
    message: String?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        if (message != null) {
            Surface(
                shape = CircleShape,
                color = ShieldEmeraldDark.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, ShieldEmerald),
                tonalElevation = 6.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = ShieldEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun LoadErrorOverlay(
    currentUrl: String,
    errorMessage: String,
    onRetry: () -> Unit,
    onEditMirror: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .background(ObsidianBg.copy(alpha = 0.96f))
            .padding(24.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.dp, ObsidianOutline),
            modifier = Modifier.width(460.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.DesktopWindows,
                    contentDescription = null,
                    tint = CinemaCrimson,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Unable to load stream page",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "$currentUrl\n($errorMessage)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaCrimson),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("retry_load_button")
                    ) {
                        Text("Retry", fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = onEditMirror,
                        border = BorderStroke(1.dp, ShieldEmerald),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("edit_mirror_error_button")
                    ) {
                        Text("Change Mirror URL", color = ShieldEmerald)
                    }
                }
            }
        }
    }
}
