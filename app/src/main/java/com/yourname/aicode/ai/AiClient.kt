package com.yourname.aicode.ai

import kotlinx.coroutines.flow.Flow

interface AiClient {
    fun stream(profile: EndpointProfile, apiKey: String, req: AiRequest): Flow<AiChunk>
    suspend fun listModels(profile: EndpointProfile, apiKey: String): List<String>
}
