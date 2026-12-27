package com.simpleiptv.tv.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.simpleiptv.tv.data.local.ChannelDao
import com.simpleiptv.tv.data.local.PlaylistDao
import com.simpleiptv.tv.data.model.ChannelEntity
import com.simpleiptv.tv.data.model.PlaylistEntity
import com.simpleiptv.tv.data.parser.M3uParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

data class ImportResult(
    val playlist: PlaylistEntity? = null,
    val error: String? = null
)

data class ScanResult(
    val importedCount: Int,
    val folderPath: String,
    val error: String? = null
)

class PlaylistRepository(
    private val context: Context,
    private val playlistDao: PlaylistDao,
    private val channelDao: ChannelDao
) {
    private val internalDir: File
        get() = File(context.filesDir, "playlists").apply { mkdirs() }

    val externalDropDir: File
        get() = File(context.getExternalFilesDir(null), "playlists").apply { mkdirs() }

    fun observePlaylists(): Flow<List<PlaylistEntity>> = playlistDao.observeAll()

    fun observeChannels(playlistId: Long): Flow<List<ChannelEntity>> =
        channelDao.observeByPlaylist(playlistId)

    fun observeGroups(playlistId: Long): Flow<List<String>> =
        channelDao.observeGroups(playlistId)

    fun observeChannel(channelId: Long): Flow<ChannelEntity?> =
        channelDao.observeById(channelId)

    suspend fun getPlaylist(playlistId: Long): PlaylistEntity? = playlistDao.getById(playlistId)

    suspend fun getChannel(channelId: Long): ChannelEntity? = channelDao.getById(channelId)

    suspend fun setFavorite(channelId: Long, isFavorite: Boolean) {
        channelDao.setFavorite(channelId, isFavorite)
    }

    suspend fun deletePlaylist(playlist: PlaylistEntity) = withContext(Dispatchers.IO) {
        runCatching { File(playlist.localPath).delete() }
        playlistDao.delete(playlist)
    }

    suspend fun importFromUri(uri: Uri): ImportResult = withContext(Dispatchers.IO) {
        try {
            val fileName = resolveFileName(uri) ?: "lista_${System.currentTimeMillis()}.m3u"
            val sanitized = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val destFile = File(internalDir, "${System.currentTimeMillis()}_$sanitized")

            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext ImportResult(error = "No se pudo leer el archivo seleccionado.")

            val title = fileName.substringBeforeLast('.').ifBlank { fileName }
            val entity = persistParsedFile(destFile, title)
                ?: return@withContext ImportResult(error = "La lista no contiene transmisiones válidas.")
            ImportResult(playlist = entity)
        } catch (e: Exception) {
            ImportResult(error = e.message ?: "Error al importar la lista.")
        }
    }

    suspend fun scanExternalFolder(): ScanResult = withContext(Dispatchers.IO) {
        val dir = externalDropDir
        return@withContext try {
            val files = dir.listFiles { file ->
                file.isFile && (
                    file.extension.equals("m3u", ignoreCase = true) ||
                        file.extension.equals("m3u8", ignoreCase = true)
                    )
            }?.sortedBy { it.name.lowercase() } ?: emptyList()

            var imported = 0
            for (file in files) {
                val title = file.nameWithoutExtension
                if (playlistDao.existsByName(title)) continue
                val destFile = File(internalDir, "${System.currentTimeMillis()}_${file.name}")
                file.copyTo(destFile, overwrite = true)
                if (persistParsedFile(destFile, title) != null) {
                    imported++
                }
            }
            ScanResult(importedCount = imported, folderPath = dir.absolutePath)
        } catch (e: Exception) {
            ScanResult(importedCount = 0, folderPath = dir.absolutePath, error = e.message)
        }
    }

    private suspend fun persistParsedFile(file: File, title: String): PlaylistEntity? {
        val content = file.readText(Charsets.UTF_8)
        val parsed = M3uParser.parse(content, fallbackTitle = title, localFilePath = file.absolutePath)
        if (parsed.channels.isEmpty()) {
            file.delete()
            return null
        }

        val playlist = PlaylistEntity(
            name = title,
            localPath = file.absolutePath,
            itemCount = parsed.channels.size,
            isDirectStream = parsed.isDirectStream
        )
        val playlistId = playlistDao.insert(playlist)
        val channels = parsed.channels.mapIndexed { index, ch ->
            ChannelEntity(
                playlistId = playlistId,
                name = ch.name,
                url = ch.url,
                groupTitle = ch.groupTitle,
                logoUrl = ch.logoUrl,
                tvgId = ch.tvgId,
                sortOrder = index
            )
        }
        channelDao.insertAll(channels)
        return playlist.copy(id = playlistId)
    }

    private fun resolveFileName(uri: Uri): String? {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return cursor.getString(idx)
                }
            }
        return uri.lastPathSegment?.substringAfterLast('/')
    }
}
