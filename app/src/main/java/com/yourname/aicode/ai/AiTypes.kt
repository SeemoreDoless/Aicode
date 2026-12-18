package com.yourname.aicode.ai

import kotlinx.serialization.Serializable

@Serializable
data class ChatMessage(val role: String, val content: String)

data class AiRequest(
    val messages: List<ChatMessage>,
    val model: String,
    val temperature: Double = 0.7,
    val stream: Boolean = true,
)

sealed interface AiChunk {
    data class Text(val s: String) : AiChunk
    data class Reasoning(val s: String) : AiChunk
    object ReasoningDone : AiChunk
    data class Status(val text: String) : AiChunk
    data class Done(val finishReason: String?) : AiChunk
    data class Error(val message: String) : AiChunk
}

enum class EndpointKind { GENERAL, CODING, LOCAL }
enum class ParamProfile { STRICT, PERMISSIVE }

@Serializable
data class EndpointProfile(
    val id: String,
    val name: String,
    val baseUrl: String,
    val kind: EndpointKind = EndpointKind.GENERAL,
    val paramProfile: ParamProfile = ParamProfile.STRICT,
    val authHeader: String = "Authorization",
    val authPrefix: String = "Bearer ",
    val contextWindow: Int = 8192,
)

@Serializable
data class ModelEntry(
    val id: String,
    val displayName: String = id,
    val profileId: String,
    val source: Source = Source.MANUAL,
) {
    enum class Source { MANUAL, PROBED }
}
