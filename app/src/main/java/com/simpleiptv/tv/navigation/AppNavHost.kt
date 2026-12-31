package com.simpleiptv.tv.navigation

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.tv.material3.ExperimentalTvMaterial3Api
import com.simpleiptv.tv.data.preferences.LastPlayback
import com.simpleiptv.tv.data.preferences.UserPreferences
import com.simpleiptv.tv.data.repository.PlaylistRepository
import com.simpleiptv.tv.ui.channels.ChannelsScreen
import com.simpleiptv.tv.ui.player.PlayerScreen
import com.simpleiptv.tv.ui.playlists.PlaylistsScreen
import com.simpleiptv.tv.ui.resume.ResumeDialog
import com.simpleiptv.tv.ui.theme.TvColors
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private object Routes {
    const val PLAYLISTS = "playlists"
    const val CHANNELS = "channels/{playlistId}"
    const val PLAYER = "player/{channelId}?url={url}&name={name}&group={group}&playlistName={playlistName}"

    fun channels(playlistId: Long) = "channels/$playlistId"

    fun player(
        channelId: Long,
        url: String,
        name: String,
        group: String,
        playlistName: String
    ): String {
        return "player/$channelId" +
            "?url=${Uri.encode(url)}" +
            "&name=${Uri.encode(name)}" +
            "&group=${Uri.encode(group)}" +
            "&playlistName=${Uri.encode(playlistName)}"
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun AppNavHost(
    repository: PlaylistRepository,
    preferences: UserPreferences
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    var checkedResume by remember { mutableStateOf(false) }
    var pendingResume by remember { mutableStateOf<LastPlayback?>(null) }

    LaunchedEffect(Unit) {
        if (!checkedResume) {
            // Al abrir la app, abrir automáticamente la última lista visitada si existe
            val lastPlaylistId = preferences.lastOpenedPlaylistId.first()
            if (lastPlaylistId != null && repository.getPlaylist(lastPlaylistId) != null) {
                navController.navigate(Routes.channels(lastPlaylistId)) {
                    launchSingleTop = true
                }
            }
            pendingResume = preferences.lastPlayback.first()
            checkedResume = true
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = Routes.PLAYLISTS
        ) {
            composable(Routes.PLAYLISTS) {
                PlaylistsScreen(
                    repository = repository,
                    onOpenPlaylist = { playlist ->
                        scope.launch { preferences.saveLastOpenedPlaylistId(playlist.id) }
                        navController.navigate(Routes.channels(playlist.id))
                    }
                )
            }

            composable(
                route = Routes.CHANNELS,
                arguments = listOf(navArgument("playlistId") { type = NavType.LongType })
            ) { backStack ->
                val playlistId = backStack.arguments?.getLong("playlistId") ?: return@composable
                ChannelsScreen(
                    playlistId = playlistId,
                    repository = repository,
                    onBack = { navController.popBackStack() },
                    onOpenChannel = { channel ->
                        navController.navigate(
                            Routes.player(
                                channelId = channel.id,
                                url = channel.url,
                                name = channel.name,
                                group = channel.groupTitle,
                                playlistName = "Lista local"
                            )
                        )
                    }
                )
            }

            composable(
                route = Routes.PLAYER,
                arguments = listOf(
                    navArgument("channelId") { type = NavType.LongType },
                    navArgument("url") { type = NavType.StringType; nullable = true },
                    navArgument("name") { type = NavType.StringType; nullable = true },
                    navArgument("group") { type = NavType.StringType; nullable = true },
                    navArgument("playlistName") { type = NavType.StringType; nullable = true }
                )
            ) { backStack ->
                val args = backStack.arguments ?: return@composable
                PlayerScreen(
                    channelId = args.getLong("channelId"),
                    fallbackUrl = args.getString("url"),
                    fallbackName = args.getString("name"),
                    fallbackGroup = args.getString("group"),
                    fallbackPlaylistName = args.getString("playlistName"),
                    repository = repository,
                    preferences = preferences,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        // Pantalla de carga inicial únicamente con spinner Material mientras se resuelve el estado inicial
        if (!checkedResume) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(TvColors.Background),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = TvColors.Primary)
            }
        }

        // Diálogo modal al iniciar la app si existe una última transmisión guardada
        pendingResume?.let { last ->
            ResumeDialog(
                lastPlayback = last,
                onContinue = {
                    pendingResume = null
                    navController.navigate(
                        Routes.player(
                            channelId = last.channelId,
                            url = last.channelUrl,
                            name = last.channelName,
                            group = last.channelGroup,
                            playlistName = last.playlistName
                        )
                    )
                },
                onGoToPlaylists = {
                    pendingResume = null
                }
            )
        }
    }
}
