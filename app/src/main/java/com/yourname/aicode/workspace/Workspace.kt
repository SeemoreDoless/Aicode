package com.yourname.aicode.workspace

data class FileNode(
    val name: String,
    val uri: String,
    val isDirectory: Boolean,
    val children: List<FileNode>? = null,
)

data class EditorTab(
    val uri: String,
    val name: String,
    val content: String,
    val dirty: Boolean = false,
)

data class ChatMsg(
    val role: String,
    val content: String,
    val reasoning: String? = null,
    val reasoningDone: Boolean = false,
)
