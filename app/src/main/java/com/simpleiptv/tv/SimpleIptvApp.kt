package com.simpleiptv.tv

import android.app.Application
import com.simpleiptv.tv.data.local.AppDatabase
import com.simpleiptv.tv.data.preferences.UserPreferences
import com.simpleiptv.tv.data.repository.PlaylistRepository

class SimpleIptvApp : Application() {
    lateinit var repository: PlaylistRepository
        private set
    lateinit var preferences: UserPreferences
        private set

    override fun onCreate() {
        super.onCreate()
        val db = AppDatabase.getInstance(this)
        repository = PlaylistRepository(
            context = this,
            playlistDao = db.playlistDao(),
            channelDao = db.channelDao()
        )
        preferences = UserPreferences(this)
    }
}
