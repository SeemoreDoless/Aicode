package com.yourname.aicode

import android.app.Application
import com.yourname.aicode.storage.SecureStore
import com.yourname.aicode.storage.SettingsRepository

class AiCodeApp : Application() {
    lateinit var secureStore: SecureStore
        private set
    lateinit var settings: SettingsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        secureStore = SecureStore(this)
        settings = SettingsRepository(this, secureStore)
    }
}
