package com.yourname.aicode.workspace

import kotlinx.serialization.Serializable
import java.util.UUID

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
    val id: String = UUID.randomUUID().toString(),
)

@Serializable
data class PromptTemplate(
    val id: String,
    val title: String,
    val body: String,
)

object PromptLibrary {
    val builtin: List<PromptTemplate> = listOf(
        PromptTemplate("p-explain", "Explain code", "Explain this code clearly:\n\n{{code}}"),
        PromptTemplate("p-tests", "Write tests", "Write unit tests for this code:\n\n{{code}}"),
        PromptTemplate("p-refactor", "Refactor", "Refactor this code for readability and correctness:\n\n{{code}}"),
        PromptTemplate("p-bugs", "Find bugs", "Find bugs and edge cases in this code:\n\n{{code}}"),
        PromptTemplate("p-summarize", "Summarize", "Summarize the following:\n\n{{text}}"),
    )
}
