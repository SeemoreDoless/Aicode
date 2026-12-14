package com.yourname.aicode.storage

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class SecureStore(ctx: Context) {
    private val masterKey = MasterKey.Builder(ctx)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val prefs = EncryptedSharedPreferences.create(
        ctx,
        "secure_store",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun putKey(profileId: String, key: String) =
        prefs.edit().putString("key_$profileId", key).apply()

    fun getKey(profileId: String): String? =
        prefs.getString("key_$profileId", null)

    fun clearKey(profileId: String) =
        prefs.edit().remove("key_$profileId").apply()
}
