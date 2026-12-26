package com.example

import android.app.Application
import com.example.data.local.AtlasDatabase
import com.example.data.local.PreferencesManager
import com.example.data.repository.AtlasRepository

class AtlasShieldApp : Application() {
    lateinit var repository: AtlasRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val database = AtlasDatabase.getInstance(this)
        val prefs = PreferencesManager(this)
        repository = AtlasRepository(
            dao = database.atlasDao(),
            preferencesManager = prefs,
        )
    }
}
