package com.simpleiptv.tv.ui.playlists

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.OutlinedButtonDefaults
import androidx.tv.material3.Text
import com.simpleiptv.tv.data.model.PlaylistEntity
import com.simpleiptv.tv.data.repository.PlaylistRepository
import com.simpleiptv.tv.ui.theme.TvColors
import com.simpleiptv.tv.ui.theme.TvShapes
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun PlaylistsScreen(
    repository: PlaylistRepository,
    onOpenPlaylist: (PlaylistEntity) -> Unit
) {
    val playlists by repository.observePlaylists().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = repository.importFromUri(uri)
            statusMessage = if (result.playlist != null) {
                "Lista importada: ${result.playlist.name} (${result.playlist.itemCount} ítems)"
            } else {
                result.error ?: "Error al importar el archivo."
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TvColors.Background)
            .padding(horizontal = 48.dp, vertical = 34.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Mis Listas Locales",
                    color = TvColors.OnSurface,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${playlists.size} lista(s) guardada(s) · Formato .m3u / .m3u8",
                    color = TvColors.OnSurfaceVariant,
                    fontSize = 15.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Button(
                onClick = {
                    try {
                        filePicker.launch(
                            arrayOf(
                                "audio/x-mpegurl",
                                "application/vnd.apple.mpegurl",
                                "application/x-mpegURL",
                                "text/plain",
                                "*/*"
                            )
                        )
                    } catch (_: ActivityNotFoundException) {
                        statusMessage =
                            "Este TV no tiene selector de archivos. Usá 'adb push' en: ${repository.externalDropDir.absolutePath}"
                    }
                },
                colors = ButtonDefaults.colors(
                    containerColor = TvColors.Primary,
                    contentColor = TvColors.OnPrimary,
                    focusedContainerColor = TvColors.OnPrimaryContainer,
                    focusedContentColor = TvColors.OnPrimary
                )
            ) {
                Text(
                    text = "Importar archivo",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = {
                    scope.launch {
                        val scan = repository.scanExternalFolder()
                        statusMessage = when {
                            scan.error != null -> "Error al escanear: ${scan.error}"
                            scan.importedCount > 0 -> "Se importaron ${scan.importedCount} lista(s) desde la carpeta local."
                            else -> "No se encontraron listas nuevas."
                        }
                    }
                },
                colors = OutlinedButtonDefaults.colors(
                    contentColor = TvColors.OnSurface,
                    focusedContainerColor = TvColors.OnSurface,
                    focusedContentColor = TvColors.Background
                )
            ) {
                Text(
                    text = "Escanear carpeta local",
                    fontSize = 16.sp
                )
            }
        }

        if (statusMessage != null) {
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(TvShapes.Pill)
                    .background(TvColors.PrimaryContainer)
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(
                    text = statusMessage.orEmpty(),
                    color = TvColors.OnPrimaryContainer,
                    fontSize = 14.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        if (playlists.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(TvShapes.Large)
                    .background(TvColors.Surface)
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Todavía no hay listas guardadas",
                        color = TvColors.OnSurface,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Importá un archivo .m3u o .m3u8 para comenzar.",
                        color = TvColors.OnSurfaceVariant,
                        fontSize = 15.sp
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                items(playlists, key = { it.id }) { playlist ->
                    PlaylistCard(
                        playlist = playlist,
                        onOpen = { onOpenPlaylist(playlist) },
                        onDelete = {
                            scope.launch {
                                repository.deletePlaylist(playlist)
                                statusMessage = "Lista eliminada: ${playlist.name}"
                            }
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun PlaylistCard(
    playlist: PlaylistEntity,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val dateText = remember(playlist.importedAt) {
        SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(playlist.importedAt))
    }

    Card(
        onClick = onOpen,
        colors = CardDefaults.colors(containerColor = TvColors.Surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(TvShapes.Small)
                        .background(TvColors.PrimaryContainer)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (playlist.isDirectStream) "HLS" else "M3U",
                        color = TvColors.OnPrimaryContainer,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(TvShapes.Pill)
                        .background(TvColors.HwBg)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (playlist.isDirectStream) "Stream único" else "${playlist.itemCount} canales",
                        color = TvColors.Hw,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column {
                Text(
                    text = playlist.name,
                    color = TvColors.OnSurface,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Importada: $dateText",
                    color = TvColors.OnSurfaceVariant,
                    fontSize = 13.sp
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Enter: Abrir",
                    color = TvColors.OnSurfaceVariant,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onDelete,
                    colors = OutlinedButtonDefaults.colors(
                        contentColor = TvColors.Live,
                        focusedContainerColor = TvColors.Live,
                        focusedContentColor = TvColors.LiveBg
                    )
                ) {
                    Text(
                        text = "Eliminar",
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}
