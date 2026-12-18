package com.yourname.aicode.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yourname.aicode.ai.EndpointProfile
import com.yourname.aicode.ai.ModelEntry
import com.yourname.aicode.viewmodel.AppState
import com.yourname.aicode.viewmodel.AppViewModel
import com.yourname.aicode.workspace.EditorTab
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScaffold(vm: AppViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val haptics = rememberHaptics()

    val openFolder = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        uri?.let {
            context.contentResolver.takePersistableUriPermission(
                it,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
            vm.openWorkspace(it)
        }
    }

    LaunchedEffect(state.toast) {
        state.toast?.let { msg ->
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            vm.clearToast()
        }
    }

    val activeProfile = state.profiles.find { it.id == state.activeProfileId }
    val activeModel = state.models.find { it.id == state.activeModelId }
    val activeTab = state.tabs.find { it.uri == state.activeTabId }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = Tokens.Surface,
                modifier = Modifier.width(320.dp),
            ) {
                ExplorerDrawer(
                    tree = state.tree,
                    onOpenFolder = { openFolder.launch(null) },
                    onFileClick = { node ->
                        haptics.tick()
                        vm.openFile(node)
                        scope.launch { drawerState.close() }
                    },
                )
            }
        },
    ) {
        Scaffold(
            modifier = Modifier.imePadding(),
            containerColor = Tokens.Bg,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Tokens.Surface,
                        titleContentColor = Tokens.TextPrimary,
                        actionIconContentColor = Tokens.TextSecondary,
                        navigationIconContentColor = Tokens.TextSecondary,
                    ),
                    title = {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier.size(26.dp).clip(RoundedCornerShape(7.dp)).background(Tokens.Accent),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("</>", color = Color.Black, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black)
                                }
                                Spacer(Modifier.width(Tokens.S2))
                                Text(activeTab?.name ?: "AiCode", style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                "${activeProfile?.name ?: "No endpoint"}  ·  ${activeModel?.displayName ?: "No model"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Tokens.TextMuted,
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Explorer")
                        }
                    },
                    actions = {
                        IconButton(onClick = { vm.showPalette(true); haptics.tick() }) {
                            Icon(Icons.Default.Search, contentDescription = "Command Palette")
                        }
                        IconButton(onClick = { vm.saveActiveTab(); haptics.tick() }) {
                            Icon(Icons.Default.Save, contentDescription = "Save")
                        }
                        IconButton(onClick = { vm.showSettings(true); haptics.tick() }) {
                            Icon(Icons.Default.Settings, contentDescription = "Settings")
                        }
                    },
                )
            },
        ) { pad ->
            BoxWithConstraints(Modifier.padding(pad).fillMaxSize()) {
                val screenW = this.maxWidth
                val wide = screenW >= 600.dp

                if (wide) {
                    var chatWidth by remember { mutableStateOf(360.dp) }
                    val density = LocalDensity.current
                    val minChat = 300.dp
                    val maxChat = (screenW * 0.6f).coerceAtLeast(minChat)

                    Row(Modifier.fillMaxSize()) {
                        EditorArea(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            state = state,
                            activeTab = activeTab,
                            activeProfile = activeProfile,
                            activeModel = activeModel,
                            onSelectTab = { vm.selectTab(it); haptics.tick() },
                            onCloseTab = { vm.closeTab(it); haptics.tick() },
                            onUpdateTab = vm::updateTabContent,
                            onOpenFolder = { openFolder.launch(null) },
                            onOpenSettings = { vm.showSettings(true) },
                            onOpenPalette = { vm.showPalette(true) },
                        )
                        Box(
                            Modifier
                                .width(6.dp)
                                .fillMaxHeight()
                                .background(Tokens.Border)
                                .pointerInput(screenW) {
                                    detectHorizontalDragGestures { change, dragAmount ->
                                        change.consume()
                                        val deltaDp = with(density) { dragAmount.toDp() }
                                        chatWidth = (chatWidth - deltaDp).coerceIn(minChat, maxChat)
                                    }
                                }
                        )
                        ChatSheet(
                            modifier = Modifier.width(chatWidth.coerceIn(minChat, maxChat)).fillMaxHeight(),
                            messages = state.messages,
                            streaming = state.streaming,
                            streamText = state.streamText,
                            streamReasoning = state.streamReasoning,
                            streamStatus = state.streamStatus,
                            reasoningDone = state.reasoningDone,
                            models = state.models,
                            activeModelId = state.activeModelId,
                            activeTab = activeTab,
                            prompts = state.prompts,
                            contextWindow = activeProfile?.contextWindow ?: 8192,
                            onModelChange = vm::setActiveModel,
                            onSend = vm::sendChat,
                            onStop = vm::stopStreaming,
                            onEditUser = vm::editAndResend,
                            onRegenerate = vm::regenerate,
                        )
                    }
                } else {
                    Column(Modifier.fillMaxSize()) {
                        EditorArea(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            state = state,
                            activeTab = activeTab,
                            activeProfile = activeProfile,
                            activeModel = activeModel,
                            onSelectTab = { vm.selectTab(it); haptics.tick() },
                            onCloseTab = { vm.closeTab(it); haptics.tick() },
                            onUpdateTab = vm::updateTabContent,
                            onOpenFolder = { openFolder.launch(null) },
                            onOpenSettings = { vm.showSettings(true) },
                            onOpenPalette = { vm.showPalette(true) },
                        )
                        Box(Modifier.height(1.dp).fillMaxWidth().background(Tokens.Border))
                        ChatSheet(
                            modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
                            messages = state.messages,
                            streaming = state.streaming,
                            streamText = state.streamText,
                            streamReasoning = state.streamReasoning,
                            streamStatus = state.streamStatus,
                            reasoningDone = state.reasoningDone,
                            models = state.models,
                            activeModelId = state.activeModelId,
                            activeTab = activeTab,
                            prompts = state.prompts,
                            contextWindow = activeProfile?.contextWindow ?: 8192,
                            onModelChange = vm::setActiveModel,
                            onSend = vm::sendChat,
                            onStop = vm::stopStreaming,
                            onEditUser = vm::editAndResend,
                            onRegenerate = vm::regenerate,
                        )
                    }
                }
            }
        }
    }

    if (state.showSettings) SettingsScreen(vm)
    if (state.showPalette) {
        CommandPalette(
            tabs = state.tabs,
            models = state.models,
            onFile = { vm.selectTab(it); vm.showPalette(false); haptics.tick() },
            onModel = { vm.setActiveModel(it); vm.showPalette(false); haptics.tick() },
            onClose = { vm.showPalette(false) },
        )
    }
}

@Composable
private fun EditorArea(
    modifier: Modifier,
    state: AppState,
    activeTab: EditorTab?,
    activeProfile: EndpointProfile?,
    activeModel: ModelEntry?,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onUpdateTab: (String, String) -> Unit,
    onOpenFolder: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPalette: () -> Unit,
) {
    Column(modifier) {
        TabStrip(
            tabs = state.tabs,
            activeId = state.activeTabId,
            onSelect = onSelectTab,
            onClose = onCloseTab,
        )
        Box(Modifier.weight(1f)) {
            if (activeTab == null) {
                EmptyWorkspace(
                    hasEndpoint = activeProfile != null,
                    hasModel = activeModel != null,
                    activeEndpointName = activeProfile?.name,
                    activeModelName = activeModel?.displayName,
                    onOpenFolder = onOpenFolder,
                    onOpenSettings = onOpenSettings,
                    onOpenPalette = onOpenPalette,
                )
            } else {
                EditorPane(
                    name = activeTab.name,
                    content = activeTab.content,
                    onChange = { onUpdateTab(activeTab.uri, it) },
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TabStrip(
    tabs: List<EditorTab>,
    activeId: String?,
    onSelect: (String) -> Unit,
    onClose: (String) -> Unit,
) {
    if (tabs.isEmpty()) return
    LazyRow(
        Modifier.fillMaxWidth().height(42.dp).background(Tokens.Surface),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(tabs, key = { it.uri }) { tab ->
            val active = tab.uri == activeId
            Column(
                Modifier.background(if (active) Tokens.Bg else Tokens.Surface)
                    .combinedClickable(
                        onClick = { onSelect(tab.uri) },
                        onLongClick = { onClose(tab.uri) },
                    )
            ) {
                Row(
                    Modifier.padding(horizontal = Tokens.S3, vertical = Tokens.S2),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        tab.name,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = if (active) Tokens.TextPrimary else Tokens.TextMuted,
                    )
                    Spacer(Modifier.width(Tokens.S1))
                    Box(
                        Modifier.size(6.dp).alpha(if (tab.dirty) 1f else 0f)
                            .clip(CircleShape).background(Tokens.Accent)
                    )
                    Spacer(Modifier.width(Tokens.S1))
                    IconButton(onClick = { onClose(tab.uri) }, modifier = Modifier.size(20.dp)) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Close",
                            modifier = Modifier.size(13.dp),
                            tint = Tokens.TextMuted,
                        )
                    }
                }
                Box(
                    Modifier.fillMaxWidth().height(2.dp)
                        .background(if (active) Tokens.Accent else Color.Transparent)
                )
            }
        }
    }
}
