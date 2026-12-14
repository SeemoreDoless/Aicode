package com.yourname.aicode.storage

import android.content.Context
import com.yourname.aicode.ai.EndpointProfile
import com.yourname.aicode.ai.ModelEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

class SettingsRepository(ctx: Context, private val secure: SecureStore) {
    private val prefs = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _profiles = MutableStateFlow(loadProfiles())
    val profiles: StateFlow<List<EndpointProfile>> = _profiles

    private val _models = MutableStateFlow(loadModels())
    val models: StateFlow<List<ModelEntry>> = _models

    private fun loadProfiles(): List<EndpointProfile> = runCatching {
        val s = prefs.getString("profiles", null) ?: return emptyList()
        json.decodeFromString(ListSerializer(EndpointProfile.serializer()), s)
    }.getOrDefault(emptyList())

    private fun loadModels(): List<ModelEntry> = runCatching {
        val s = prefs.getString("models", null) ?: return emptyList()
        json.decodeFromString(ListSerializer(ModelEntry.serializer()), s)
    }.getOrDefault(emptyList())

    fun saveProfiles(list: List<EndpointProfile>) {
        _profiles.value = list
        prefs.edit()
            .putString("profiles", json.encodeToString(ListSerializer(EndpointProfile.serializer()), list))
            .apply()
    }

    fun saveModels(list: List<ModelEntry>) {
        _models.value = list
        prefs.edit()
            .putString("models", json.encodeToString(ListSerializer(ModelEntry.serializer()), list))
            .apply()
    }

    fun getKey(profileId: String): String? = secure.getKey(profileId)
    fun putKey(profileId: String, key: String) = secure.putKey(profileId, key)
}
