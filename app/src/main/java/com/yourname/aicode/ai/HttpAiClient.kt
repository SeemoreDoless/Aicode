package com.yourname.aicode.ai

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

class HttpAiClient(
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.SECONDS)
        .build()
) : AiClient {

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
    }

    private fun normalizeBase(baseUrl: String): String =
        baseUrl.trim().trimEnd('/').removeSuffix("/chat/completions")

    private fun Request.Builder.auth(profile: EndpointProfile, apiKey: String) = apply {
        if (apiKey.isNotBlank()) addHeader(profile.authHeader, profile.authPrefix + apiKey)
    }

    override fun stream(profile: EndpointProfile, apiKey: String, req: AiRequest): Flow<AiChunk> = flow {
        val url = normalizeBase(profile.baseUrl) + "/chat/completions"

        val bodyMap = mutableMapOf<String, Any?>(
            "model" to req.model,
            "stream" to req.stream,
            "temperature" to req.temperature,
        )
        ParamSanitizer.sanitize(bodyMap, profile.paramProfile)

        val bodyJson = buildJsonObject {
            bodyMap.forEach { (k, v) ->
                when (v) {
                    is String -> put(k, JsonPrimitive(v))
                    is Boolean -> put(k, JsonPrimitive(v))
                    is Number -> put(k, JsonPrimitive(v))
                    null -> put(k, JsonNull)
                }
            }
            put("messages", buildJsonArray {
                req.messages.forEach { m ->
                    add(buildJsonObject {
                        put("role", JsonPrimitive(m.role))
                        put("content", JsonPrimitive(m.content))
                    })
                }
            })
        }

        val body = json.encodeToString(JsonObject.serializer(), bodyJson)
            .toRequestBody("application/json".toMediaType())

        val request = Request.Builder()
            .url(url)
            .auth(profile, apiKey)
            .addHeader("Accept", "text/event-stream")
            .post(body)
            .build()

        try {
            http.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val errText = resp.body?.string()?.take(300).orEmpty()
                    emit(AiChunk.Error("HTTP ${resp.code}: $errText"))
                    return@flow
                }
                val respBody = resp.body ?: run {
                    emit(AiChunk.Error("Empty response body"))
                    return@flow
                }
                val src = respBody.source()
                val parser = ThinkStreamParser()
                while (!src.exhausted()) {
                    val line = src.readUtf8Line() ?: break
                    if (line.isEmpty() || !line.startsWith("data:")) continue
                    val data = line.removePrefix("data:").trim()
                    if (data == "[DONE]") break

                    val obj = runCatching { json.parseToJsonElement(data).jsonObject }.getOrNull() ?: continue

                    val type = obj["type"]?.jsonPrimitive?.contentOrNull
                    if (type == "status") {
                        obj["text"]?.jsonPrimitive?.contentOrNull?.let { emit(AiChunk.Status(it)) }
                        continue
                    }

                    val choice = obj["choices"]?.jsonArray?.firstOrNull()?.jsonObject ?: continue
                    val delta = choice["delta"]?.jsonObject

                    val reasoning = delta?.get("reasoning_content")?.jsonPrimitive?.contentOrNull
                    if (!reasoning.isNullOrEmpty()) emit(AiChunk.Reasoning(reasoning))

                    val content = delta?.get("content")?.jsonPrimitive?.contentOrNull
                    if (!content.isNullOrEmpty()) parser.feed(content).forEach { emit(it) }

                    val finish = choice["finish_reason"]?.jsonPrimitive?.contentOrNull
                    if (finish != null) emit(AiChunk.Done(finish))
                }
                parser.flush().forEach { emit(it) }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emit(AiChunk.Error(e.message ?: "Network error"))
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun listModels(profile: EndpointProfile, apiKey: String): List<String> =
        withContext(Dispatchers.IO) {
            val url = normalizeBase(profile.baseUrl) + "/models"
            val req = Request.Builder()
                .url(url)
                .auth(profile, apiKey)
                .get()
                .build()
            runCatching {
                http.newCall(req).execute().use { r ->
                    if (!r.isSuccessful) return@use emptyList()
                    val obj = json.parseToJsonElement(r.body!!.string()).jsonObject
                    obj["data"]?.jsonArray?.mapNotNull {
                        it.jsonObject["id"]?.jsonPrimitive?.contentOrNull
                    } ?: emptyList()
                }
            }.getOrDefault(emptyList())
        }
}
