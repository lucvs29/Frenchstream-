package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.adblock.BlockReason
import com.example.adblock.BlockedEvent
import com.example.data.BookmarkItem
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
fun TvSideOverlayHost(
    uiState: BrowserUiState,
    settings: StreamSettings,
    sessionBlockedCount: Int,
    popupBlockedCount: Int,
    recentBlockedEvents: List<BlockedEvent>,
    viewModel: StreamBrowserViewModel,
    onClosePanel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        // Scrim behind active panel
        AnimatedVisibility(
            visible = uiState.activePanel != ActivePanel.NONE,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.62f))
                    .clickable(onClick = onClosePanel)
            )
        }

        // URL / Search Dialog Overlay
        AnimatedVisibility(
            visible = uiState.activePanel == ActivePanel.URL_BAR,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            UrlSearchPanel(
                currentUrl = uiState.currentUrl,
                onSubmit = { input -> viewModel.loadUrl(input) },
                onClose = onClosePanel
            )
        }

        // Right-hand Drawer Panel for AdBlock / Bookmarks / Settings
        AnimatedVisibility(
            visible = uiState.activePanel == ActivePanel.ADBLOCK ||
                uiState.activePanel == ActivePanel.BOOKMARKS ||
                uiState.activePanel == ActivePanel.SETTINGS,
            enter = slideInHorizontally { it } + fadeIn(),
            exit = slideOutHorizontally { it } + fadeOut(),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianOutline),
                tonalElevation = 12.dp,
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(min = 320.dp, max = 440.dp)
                    .fillMaxWidth(0.92f)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                when (uiState.activePanel) {
                    ActivePanel.ADBLOCK -> AdBlockPanelContent(
                        settings = settings,
                        sessionBlockedCount = sessionBlockedCount,
                        popupBlockedCount = popupBlockedCount,
                        recentEvents = recentBlockedEvents,
                        onToggleAdBlock = viewModel::toggleAdBlock,
                        onToggleStrictPopup = viewModel::setStrictPopupBlock,
                        onToggleCosmetic = viewModel::setCosmeticFilterEnabled,
                        onBlockDomain = viewModel::addCustomBlockedDomain,
                        onAllowDomain = viewModel::addWhitelistedDomain,
                        onRemoveAllowed = viewModel::removeWhitelistedDomain,
                        onResetSession = viewModel::resetSessionStats,
                        onClose = onClosePanel
                    )
                    ActivePanel.BOOKMARKS -> BookmarksPanelContent(
                        currentUrl = uiState.currentUrl,
                        settings = settings,
                        onNavigate = viewModel::loadUrl,
                        onBookmarkCurrent = viewModel::bookmarkCurrentPage,
                        onRemoveBookmark = viewModel::removeBookmark,
                        onUpdateHomeMirror = viewModel::updateHomeUrl,
                        onClose = onClosePanel
                    )
                    ActivePanel.SETTINGS -> SettingsPanelContent(
                        settings = settings,
                        onToggleDesktop = viewModel::toggleDesktopMode,
                        onTogglePointer = viewModel::togglePointerMode,
                        onSetCursorSpeed = viewModel::setCursorSpeed,
                        onClearCache = viewModel::clearWebCache,
                        onClose = onClosePanel
                    )
                    else -> Unit
                }
            }
        }
    }
}

@Composable
private fun UrlSearchPanel(
    currentUrl: String,
    onSubmit: (String) -> Unit,
    onClose: () -> Unit
) {
    var textValue by remember(currentUrl) { mutableStateOf(currentUrl) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.5.dp, ShieldEmerald.copy(alpha = 0.7f)),
        tonalElevation = 14.dp,
        modifier = Modifier
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = 72.dp, start = 16.dp, end = 16.dp)
            .widthIn(max = 620.dp)
            .fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Go to URL or Search French-Stream",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_url_panel")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.cd_close_panel),
                        tint = TextSecondary
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = textValue,
                onValueChange = { textValue = it },
                singleLine = true,
                placeholder = { Text("Enter URL (french-stream.net) or movie title...") },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = ShieldEmerald)
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { onSubmit(textValue) }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ShieldEmerald,
                    unfocusedBorderColor = ObsidianOutline,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .testTag("url_input_field")
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = { textValue = StreamSettings.DEFAULT_HOME_URL },
                    border = BorderStroke(1.dp, ObsidianOutline),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Reset Default", color = TextSecondary)
                }
                Button(
                    onClick = { onSubmit(textValue) },
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaCrimson),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("url_go_button")
                ) {
                    Text("Open", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun AdBlockPanelContent(
    settings: StreamSettings,
    sessionBlockedCount: Int,
    popupBlockedCount: Int,
    recentEvents: List<BlockedEvent>,
    onToggleAdBlock: () -> Unit,
    onToggleStrictPopup: (Boolean) -> Unit,
    onToggleCosmetic: (Boolean) -> Unit,
    onBlockDomain: (String) -> Unit,
    onAllowDomain: (String) -> Unit,
    onRemoveAllowed: (String) -> Unit,
    onResetSession: () -> Unit,
    onClose: () -> Unit
) {
    var domainInput by remember { mutableStateOf("") }
    val closeFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        closeFocus.requestFocus()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp)
    ) {
        PanelHeader(
            icon = Icons.Filled.Shield,
            iconTint = ShieldEmerald,
            title = "AdBlock Shield",
            closeFocusRequester = closeFocus,
            onClose = onClose
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Stats Summary Cards
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            StatTile("Session", "$sessionBlockedCount", ShieldEmerald, Modifier.weight(1f))
            StatTile("Popups", "$popupBlockedCount", CinemaCrimson, Modifier.weight(1f))
            StatTile("Lifetime", "${settings.totalBlockedLifetime}", AmberWarning, Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Toggles
        SettingSwitchRow(
            title = "Ad & Tracker Shield",
            subtitle = "Block ad networks & tracking scripts",
            checked = settings.adBlockEnabled,
            onCheckedChange = { onToggleAdBlock() },
            testTag = "switch_adblock_master"
        )
        SettingSwitchRow(
            title = "Strict Popup & Redirect Guard",
            subtitle = "Stop pop-unders & hijack tabs",
            checked = settings.strictPopupBlock,
            onCheckedChange = onToggleStrictPopup,
            testTag = "switch_popup_guard"
        )
        SettingSwitchRow(
            title = "Cosmetic Overlay Cleaner",
            subtitle = "Hide banners & invisible player traps",
            checked = settings.cosmeticFilterEnabled,
            onCheckedChange = onToggleCosmetic,
            testTag = "switch_cosmetic_cleaner"
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Quick custom domain block input
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = domainInput,
                onValueChange = { domainInput = it },
                singleLine = true,
                placeholder = { Text("Block domain (e.g. ads.net)") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("custom_block_domain_input")
            )
            Button(
                onClick = {
                    if (domainInput.isNotBlank()) {
                        onBlockDomain(domainInput)
                        domainInput = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CinemaCrimson),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("add_custom_block_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Block domain")
            }
        }

        if (settings.whitelistedDomains.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Allowed: ${settings.whitelistedDomains.joinToString(", ")}",
                style = MaterialTheme.typography.labelSmall,
                color = ShieldEmerald,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable {
                    settings.whitelistedDomains.firstOrNull()?.let(onRemoveAllowed)
                }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Recent Blocked Activity",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            TextButton(onClick = onResetSession) {
                Text("Clear Log", color = TextSecondary)
            }
        }

        HorizontalDivider(color = ObsidianOutline)
        Spacer(modifier = Modifier.height(6.dp))

        if (recentEvents.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = ShieldEmerald.copy(alpha = 0.7f),
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No ads blocked yet on this page",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(recentEvents, key = { it.id }) { event ->
                    BlockedEventRow(event = event, onAllow = { onAllowDomain(event.host) })
                }
            }
        }
    }
}

@Composable
private fun BlockedEventRow(
    event: BlockedEvent,
    onAllow: () -> Unit
) {
    val tagLabel = when (event.reason) {
        BlockReason.POPUP_WINDOW -> "POPUP"
        BlockReason.REDIRECT_HIJACK -> "REDIRECT"
        BlockReason.AD_HOST -> "AD HOST"
        BlockReason.AD_URL_PATTERN -> "TRACKER"
        BlockReason.CUSTOM_RULE -> "CUSTOM"
    }
    val tagColor = when (event.reason) {
        BlockReason.POPUP_WINDOW, BlockReason.REDIRECT_HIJACK -> CinemaCrimson
        else -> AmberWarning
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ObsidianBg.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = tagColor.copy(alpha = 0.18f)
            ) {
                Text(
                    text = tagLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = tagColor,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.host,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = event.url,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(onClick = onAllow) {
                Text("Allow", color = ShieldEmerald, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun BookmarksPanelContent(
    currentUrl: String,
    settings: StreamSettings,
    onNavigate: (String) -> Unit,
    onBookmarkCurrent: () -> Unit,
    onRemoveBookmark: (BookmarkItem) -> Unit,
    onUpdateHomeMirror: (String) -> Unit,
    onClose: () -> Unit
) {
    var mirrorInput by remember(settings.homeUrl) { mutableStateOf(settings.homeUrl) }
    val closeFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        closeFocus.requestFocus()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp)
    ) {
        PanelHeader(
            icon = Icons.Filled.Bookmarks,
            iconTint = CinemaCrimson,
            title = "Channels & Mirrors",
            closeFocusRequester = closeFocus,
            onClose = onClose
        )

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = onBookmarkCurrent,
            colors = ButtonDefaults.buttonColors(containerColor = ShieldEmeraldDark),
            border = BorderStroke(1.dp, ShieldEmerald),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("bookmark_current_button")
        ) {
            Icon(Icons.Filled.BookmarkAdd, contentDescription = null, tint = ShieldEmerald)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Bookmark Current Page", color = Color.White)
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(settings.bookmarks, key = { "${it.title}_${it.url}" }) { item ->
                var isFocused by remember { mutableStateOf(false) }
                Surface(
                    onClick = { onNavigate(item.url) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isFocused) ObsidianSurfaceVariant else ObsidianBg.copy(alpha = 0.7f),
                    border = BorderStroke(
                        if (isFocused) 2.dp else 1.dp,
                        if (isFocused) ShieldEmerald else ObsidianOutline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .onFocusChanged { isFocused = it.hasFocus }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Language,
                            contentDescription = null,
                            tint = if (item.isBuiltIn) CinemaCrimson else ShieldEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.url,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!item.isBuiltIn) {
                            IconButton(onClick = { onRemoveBookmark(item) }) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Delete bookmark",
                                    tint = TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = ObsidianOutline)
        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Primary Mirror URL",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = mirrorInput,
                onValueChange = { mirrorInput = it },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("home_mirror_input")
            )
            Button(
                onClick = { onUpdateHomeMirror(mirrorInput) },
                colors = ButtonDefaults.buttonColors(containerColor = CinemaCrimson),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("save_mirror_button")
            ) {
                Text("Save")
            }
        }
    }
}

@Composable
private fun SettingsPanelContent(
    settings: StreamSettings,
    onToggleDesktop: () -> Unit,
    onTogglePointer: () -> Unit,
    onSetCursorSpeed: (Float) -> Unit,
    onClearCache: () -> Unit,
    onClose: () -> Unit
) {
    val closeFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        closeFocus.requestFocus()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp)
    ) {
        PanelHeader(
            icon = Icons.Filled.Settings,
            iconTint = ShieldEmerald,
            title = "TV Browser Settings",
            closeFocusRequester = closeFocus,
            onClose = onClose
        )

        Spacer(modifier = Modifier.height(12.dp))

        SettingSwitchRow(
            title = "TV Desktop Layout",
            subtitle = "Render full widescreen desktop site",
            checked = settings.desktopMode,
            onCheckedChange = { onToggleDesktop() },
            testTag = "switch_desktop_mode"
        )

        SettingSwitchRow(
            title = "D-Pad Virtual Pointer",
            subtitle = "Control mouse cursor with TV remote",
            checked = settings.pointerMode,
            onCheckedChange = { onTogglePointer() },
            testTag = "switch_pointer_mode"
        )

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Cursor Speed",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            listOf("Slow" to 0.65f, "Normal" to 1.0f, "Fast" to 1.6f).forEach { (label, speed) ->
                val selected = kotlin.math.abs(settings.cursorSpeed - speed) < 0.1f
                OutlinedButton(
                    onClick = { onSetCursorSpeed(speed) },
                    border = BorderStroke(
                        if (selected) 2.dp else 1.dp,
                        if (selected) ShieldEmerald else ObsidianOutline
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = label,
                        color = if (selected) ShieldEmerald else TextSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        OutlinedButton(
            onClick = onClearCache,
            border = BorderStroke(1.dp, ObsidianOutline),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("clear_cache_button")
        ) {
            Icon(Icons.Filled.DeleteSweep, contentDescription = null, tint = TextSecondary)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Clear Web Cache", color = TextPrimary)
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(color = ObsidianOutline)
        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Android TV Remote Controls",
            style = MaterialTheme.typography.titleMedium,
            color = ShieldEmerald
        )
        Spacer(modifier = Modifier.height(8.dp))
        RemoteHintRow("D-Pad Arrows", "Move pointer & scroll near screen edges")
        RemoteHintRow("OK / Center", "Click video player, links, or buttons")
        RemoteHintRow("Up at Top Edge", "Jump focus to top control bar")
        RemoteHintRow("Menu / Info", "Show or hide top control bar")
        RemoteHintRow("CH+ / CH-", "Fast scroll page up or down")
        RemoteHintRow("Back", "Exit fullscreen video or go back")
    }
}

@Composable
private fun PanelHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    title: String,
    closeFocusRequester: FocusRequester,
    onClose: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = icon, contentDescription = null, tint = iconTint)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
        }
        TvIconButton(
            icon = Icons.Filled.Close,
            contentDescription = stringResource(R.string.cd_close_panel),
            onClick = onClose,
            modifier = Modifier.focusRequester(closeFocusRequester),
            testTag = "close_side_panel"
        )
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ObsidianBg,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    var isFocused by remember { mutableStateOf(false) }
    Surface(
        onClick = { onCheckedChange(!checked) },
        shape = RoundedCornerShape(12.dp),
        color = if (isFocused) ObsidianSurfaceVariant else ObsidianBg.copy(alpha = 0.55f),
        border = BorderStroke(
            if (isFocused) 2.dp else 1.dp,
            if (isFocused) ShieldEmerald else ObsidianOutline.copy(alpha = 0.5f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .minimumInteractiveComponentSize()
            .onFocusChanged { isFocused = it.hasFocus }
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = checked,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = ShieldEmerald
                )
            )
        }
    }
}

@Composable
private fun RemoteHintRow(keyLabel: String, actionLabel: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = ObsidianSurfaceVariant,
            border = BorderStroke(1.dp, ObsidianOutline),
            modifier = Modifier.width(116.dp)
        ) {
            Text(
                text = keyLabel,
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = actionLabel,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
    }
}
