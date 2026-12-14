package com.yourname.aicode.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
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

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                ExplorerDrawer(
                    tree = state.tree,
                    onOpenFolder = { openFolder.launch(null) },
                    onFileClick = { node ->
                        vm.openFile(node)
                        scope.launch { drawerState.close() }
                    },
                )
            }
        },
    ) {
        Scaffold(
            modifier = Modifier.imePadding(),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(state.tabs.find { it.uri == state.activeTabId }?.name ?: "AiCode")
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Explorer")
                        }
                    },
                    actions = {
                        IconButton(onClick = { vm.showPalette(true) }) {
                            Icon(Icons.Default.Search, contentDescription = "Command Palette")
                        }
                        IconButton(onClick = { vm.saveActiveTab() }) {
                            Icon(Icons.Default.Save, contentDescription = "Save")
                        }
                        IconButton(onClick = { vm.showSettings(true) }) {
                            Icon(Icons.Default.Settings, contentDescription = "Settings")
                        }
                    },
                )
            },
        ) { pad ->
            Column(Modifier.padding(pad).fillMaxSize()) {
                TabStrip(
                    tabs = state.tabs,
                    activeId = state.activeTabId,
                    onSelect = vm::selectTab,
                    onClose = vm::closeTab,
                )
                Box(Modifier.weight(1f)) {
                    val active = state.tabs.find { it.uri == state.activeTabId }
                    if (active == null) {
                        EmptyEditorHint()
                    } else {
                        EditorPane(
                            content = active.content,
                            onChange = { vm.updateTabContent(active.uri, it) },
                        )
                    }
                }
                ChatSheet(
                    messages = state.messages,
                    streaming = state.streaming,
                    streamText = state.streamText,
                    streamReasoning = state.streamReasoning,
                    reasoningDone = state.reasoningDone,
                    models = state.models,
                    activeModelId = state.activeModelId,
                    onModelChange = vm::setActiveModel,
                    onSend = vm::sendChat,
                    onStop = vm::stopStreaming,
                )
            }
        }
    }

    if (state.showSettings) SettingsScreen(vm)
    if (state.showPalette) {
        CommandPalette(
            tabs = state.tabs,
            models = state.models,
            onFile = {
                vm.selectTab(it)
                vm.showPalette(false)
            },
            onModel = {
                vm.setActiveModel(it)
                vm.showPalette(false)
            },
            onClose = { vm.showPalette(false) },
        )
    }
}

@Composable
private fun TabStrip(
    tabs: List<EditorTab>,
    activeId: String?,
    onSelect: (String) -> Unit,
    onClose: (String) -> Unit,
) {
    if (tabs.isEmpty()) return
    LazyRow(
        Modifier.fillMaxWidth().height(44.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(tabs, key = { it.uri }) { tab ->
            Surface(
                color = if (tab.uri == activeId) {
                    MaterialTheme.colorScheme.surface
                } else {
                    MaterialTheme.colorScheme.background
                },
                onClick = { onSelect(tab.uri) },
            ) {
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        tab.name,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                    )
                    if (tab.dirty) {
                        Text(" ●", color = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.width(4.dp))
                    IconButton(
                        onClick = { onClose(tab.uri) },
                        modifier = Modifier.size(20.dp),
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Close",
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyEditorHint() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            "Open a folder → tap a file",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
