package com.yourname.aicode.viewmodel

import android.app.Application
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yourname.aicode.AiCodeApp
import com.yourname.aicode.ai.AiChunk
import com.yourname.aicode.ai.AiClient
import com.yourname.aicode.ai.AiRequest
import com.yourname.aicode.ai.ChatMessage
import com.yourname.aicode.ai.EndpointKind
import com.yourname.aicode.ai.EndpointProfile
import com.yourname.aicode.ai.HttpAiClient
import com.yourname.aicode.ai.ModelEntry
import com.yourname.aicode.workspace.ChatMsg
import com.yourname.aicode.workspace.EditorTab
import com.yourname.aicode.workspace.FileNode
import com.yourname.aicode.workspace.PromptLibrary
import com.yourname.aicode.workspace.PromptTemplate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AppState(
    val profiles: List<EndpointProfile> = emptyList(),
    val activeProfileId: String? = null,
    val models: List<ModelEntry> = emptyList(),
    val activeModelId: String? = null,
    val workspaceUri: String? = null,
    val tree: List<FileNode> = emptyList(),
    val tabs: List<EditorTab> = emptyList(),
    val activeTabId: String? = null,
    val messages: List<ChatMsg> = emptyList(),
    val prompts: List<PromptTemplate> = PromptLibrary.builtin,
    val streaming: Boolean = false,
    val streamText: String = "",
    val streamReasoning: String = "",
    val streamStatus: String? = null,
    val reasoningDone: Boolean = false,
    val showSettings: Boolean = false,
    val showPalette: Boolean = false,
    val toast: String? = null,
)

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = (app as AiCodeApp).settings
    private val client: AiClient = HttpAiClient()
    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = _state
    private var streamJob: Job? = null

    init {
        viewModelScope.launch {
            repo.profiles.collect { list ->
                _state.value = _state.value.copy(
                    profiles = list,
                    activeProfileId = _state.value.activeProfileId ?: list.firstOrNull()?.id,
                )
            }
        }
        viewModelScope.launch {
            repo.models.collect { list ->
                _state.value = _state.value.copy(
                    models = list,
                    activeModelId = _state.value.activeModelId ?: list.firstOrNull()?.id,
                )
            }
        }
    }

    fun upsertProfile(p: EndpointProfile, key: String) {
        val current = _state.value.profiles.toMutableList()
        val idx = current.indexOfFirst { it.id == p.id }
        if (idx >= 0) current[idx] = p else current.add(p)
        repo.saveProfiles(current)
        if (key.isNotBlank()) repo.putKey(p.id, key)
    }

    fun deleteProfile(id: String) {
        val current = _state.value.profiles.filterNot { it.id == id }
        repo.saveProfiles(current)
    }

    fun setActiveProfile(id: String) { _state.value = _state.value.copy(activeProfileId = id) }
    fun setActiveModel(id: String) { _state.value = _state.value.copy(activeModelId = id) }
    fun addModel(m: ModelEntry) {
        val list = _state.value.models + m
        repo.saveModels(list)
        _state.value = _state.value.copy(activeModelId = m.id)
    }
    fun showSettings(show: Boolean) { _state.value = _state.value.copy(showSettings = show) }
    fun showPalette(show: Boolean) { _state.value = _state.value.copy(showPalette = show) }
    fun clearToast() { _state.value = _state.value.copy(toast = null) }

    fun selectTab(uri: String) {
        if (_state.value.tabs.any { it.uri == uri }) {
            _state.value = _state.value.copy(activeTabId = uri)
        }
    }

    fun openWorkspace(uri: Uri) {
        viewModelScope.launch {
            val tree = withContext(Dispatchers.IO) { buildTree(uri) }
            _state.value = _state.value.copy(workspaceUri = uri.toString(), tree = tree)
        }
    }

    private fun buildTree(uri: Uri): List<FileNode> {
        val root = DocumentFile.fromTreeUri(getApplication<Application>(), uri) ?: return emptyList()
        return root.listFiles()
            .sortedWith(compareBy({ !it.isDirectory }, { it.name?.lowercase() ?: "" }))
            .map { f -> toNode(f) }
    }

    private fun toNode(f: DocumentFile): FileNode {
        val children = if (f.isDirectory) {
            f.listFiles()
                .sortedWith(compareBy({ !it.isDirectory }, { it.name?.lowercase() ?: "" }))
                .map { toNode(it) }
        } else null
        return FileNode(f.name ?: "?", f.uri.toString(), f.isDirectory, children)
    }

    fun openFile(node: FileNode) {
        if (node.isDirectory) return
        viewModelScope.launch {
            val existing = _state.value.tabs.find { it.uri == node.uri }
            if (existing != null) {
                _state.value = _state.value.copy(activeTabId = existing.uri)
                return@launch
            }
            val content = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver
                        .openInputStream(Uri.parse(node.uri))?.bufferedReader()?.readText() ?: ""
                }.getOrDefault("")
            }
            val tab = EditorTab(node.uri, node.name, content)
            _state.value = _state.value.copy(tabs = _state.value.tabs + tab, activeTabId = tab.uri)
        }
    }

    fun updateTabContent(uri: String, content: String) {
        _state.value = _state.value.copy(tabs = _state.value.tabs.map {
            if (it.uri == uri) it.copy(content = content, dirty = true) else it
        })
    }

    fun closeTab(uri: String) {
        val newTabs = _state.value.tabs.filterNot { it.uri == uri }
        _state.value = _state.value.copy(
            tabs = newTabs,
            activeTabId = if (_state.value.activeTabId == uri) newTabs.firstOrNull()?.uri else _state.value.activeTabId,
        )
    }

    fun saveActiveTab() {
        val st = _state.value
        val tab = st.tabs.find { it.uri == st.activeTabId } ?: return
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver
                        .openOutputStream(Uri.parse(tab.uri), "wt")?.bufferedWriter()?.use { it.write(tab.content) }
                    true
                }.getOrDefault(false)
            }
            _state.value = _state.value.copy(
                toast = if (ok) "Saved ${tab.name}" else "Save failed",
                tabs = _state.value.tabs.map { if (it.uri == tab.uri) it.copy(dirty = false) else it },
            )
        }
    }

    fun stopStreaming() {
        streamJob?.cancel()
        val st = _state.value
        val partial = if (st.streamText.isNotBlank() || st.streamReasoning.isNotBlank()) {
            st.messages + ChatMsg("assistant", st.streamText, st.streamReasoning.ifBlank { null }, true)
        } else st.messages
        _state.value = st.copy(
            messages = partial,
            streaming = false,
            streamText = "",
            streamReasoning = "",
            streamStatus = null,
            reasoningDone = false,
        )
    }

    private fun preflight(): Triple<EndpointProfile, String, String>? {
        val st = _state.value
        val profile = st.profiles.find { it.id == st.activeProfileId }
        if (profile == null) {
            _state.value = st.copy(toast = "Add an endpoint first")
            return null
        }
        val key = repo.getKey(profile.id).orEmpty()
        if (profile.kind != EndpointKind.LOCAL && key.isBlank()) {
            _state.value = st.copy(toast = "No API key for profile")
            return null
        }
        val model = st.activeModelId ?: st.models.firstOrNull { it.profileId == profile.id }?.id
        if (model == null) {
            _state.value = st.copy(toast = "Add a model")
            return null
        }
        return Triple(profile, key, model)
    }

    fun sendChat(prompt: String) {
        val (profile, key, model) = preflight() ?: return
        val history = _state.value.messages + ChatMsg("user", prompt)
        _state.value = _state.value.copy(messages = history)
        launchStream(history, profile, key, model)
    }

    fun editAndResend(index: Int, newText: String) {
        val (profile, key, model) = preflight() ?: return
        val st = _state.value
        val truncated = st.messages.take(index.coerceIn(0, st.messages.size))
        val history = truncated + ChatMsg("user", newText)
        _state.value = st.copy(messages = history)
        launchStream(history, profile, key, model)
    }

    fun regenerate() {
        val (profile, key, model) = preflight() ?: return
        val st = _state.value
        val lastUser = st.messages.indexOfLast { it.role == "user" }
        if (lastUser < 0) return
        val history = st.messages.take(lastUser + 1)
        _state.value = st.copy(messages = history)
        launchStream(history, profile, key, model)
    }

    private fun launchStream(
        history: List<ChatMsg>,
        profile: EndpointProfile,
        key: String,
        model: String,
    ) {
        val st = _state.value
        _state.value = st.copy(
            streaming = true,
            streamText = "",
            streamReasoning = "",
            streamStatus = null,
            reasoningDone = false,
        )

        val activeTab = st.tabs.find { it.uri == st.activeTabId }
        val apiMessages = buildList {
            if (activeTab != null) {
                add(ChatMessage("system", "Current open file: ${activeTab.name}\n```\n${activeTab.content}\n```"))
            }
            history.forEach { add(ChatMessage(it.role, it.content)) }
        }

        streamJob?.cancel()
        streamJob = viewModelScope.launch {
            val req = AiRequest(messages = apiMessages, model = model)
            var text = ""
            var reasoning = ""
            var reasoningDone = false
            var errored = false

            client.stream(profile, key, req).collect { chunk ->
                when (chunk) {
                    is AiChunk.Text -> {
                        if (reasoning.isNotEmpty() && !reasoningDone) reasoningDone = true
                        text += chunk.s
                    }
                    is AiChunk.Reasoning -> reasoning += chunk.s
                    AiChunk.ReasoningDone -> reasoningDone = true
                    is AiChunk.Status -> { _state.value = _state.value.copy(streamStatus = chunk.text) }
                    is AiChunk.Done -> { if (reasoning.isNotEmpty()) reasoningDone = true }
                    is AiChunk.Error -> {
                        errored = true
                        _state.value = _state.value.copy(toast = chunk.message)
                    }
                }
                _state.value = _state.value.copy(
                    streamText = text,
                    streamReasoning = reasoning,
                    reasoningDone = reasoningDone,
                )
            }

            if (!errored || text.isNotBlank() || reasoning.isNotBlank()) {
                val final = ChatMsg("assistant", text, reasoning.ifBlank { null }, true)
                _state.value = _state.value.copy(
                    messages = _state.value.messages + final,
                    streaming = false,
                    streamText = "",
                    streamReasoning = "",
                    streamStatus = null,
                    reasoningDone = false,
                )
            } else {
                _state.value = _state.value.copy(streaming = false, streamStatus = null)
            }
        }
    }
}
