package com.simpleiptv.tv.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val localPath: String,
    val itemCount: Int,
    val isDirectStream: Boolean = false,
    val importedAt: Long = System.currentTimeMillis()
)
