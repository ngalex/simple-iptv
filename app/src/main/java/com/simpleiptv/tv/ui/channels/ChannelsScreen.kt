package com.simpleiptv.tv.ui.channels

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.FilterChip
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.OutlinedButtonDefaults
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.simpleiptv.tv.data.model.ChannelEntity
import com.simpleiptv.tv.data.repository.PlaylistRepository
import com.simpleiptv.tv.ui.theme.TvColors
import com.simpleiptv.tv.ui.theme.TvShapes
import kotlinx.coroutines.launch

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun ChannelsScreen(
    playlistId: Long,
    repository: PlaylistRepository,
    onBack: () -> Unit,
    onOpenChannel: (ChannelEntity) -> Unit
) {
    val channels by repository.observeChannels(playlistId).collectAsState(initial = emptyList())
    val groups by repository.observeGroups(playlistId).collectAsState(initial = emptyList())
    var playlistName by remember { mutableStateOf("Lista local") }
    var selectedFilter by remember { mutableStateOf("Favoritos") }
    var searchQuery by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    LaunchedEffect(playlistId) {
        playlistName = repository.getPlaylist(playlistId)?.name ?: "Lista local"
    }

    val allChips = remember(groups) {
        listOf("Favoritos", "Todos") + groups
    }

    val filteredChannels = remember(channels, selectedFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        channels.filter { ch ->
            val matchGroup = when (selectedFilter) {
                "Todos" -> true
                "Favoritos" -> ch.isFavorite
                else -> ch.groupTitle == selectedFilter
            }
            val matchQuery = q.isEmpty() ||
                ch.name.lowercase().contains(q) ||
                ch.groupTitle.lowercase().contains(q)
            matchGroup && matchQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TvColors.Background)
            .padding(horizontal = 48.dp, vertical = 30.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = onBack,
                    colors = OutlinedButtonDefaults.colors(
                        contentColor = TvColors.OnSurface,
                        focusedContainerColor = TvColors.OnSurface,
                        focusedContentColor = TvColors.Background
                    )
                ) {
                    Text(text = "Listas", fontSize = 15.sp)
                }
                Spacer(modifier = Modifier.width(18.dp))
                Column {
                    Text(
                        text = playlistName,
                        color = TvColors.OnSurface,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${filteredChannels.size} de ${channels.size} canales",
                        color = TvColors.OnSurfaceVariant,
                        fontSize = 14.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) {
                items(allChips) { chip ->
                    FilterChip(
                        selected = selectedFilter == chip,
                        onClick = { selectedFilter = chip }
                    ) {
                        Text(
                            text = chip,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Buscar canal...", color = TvColors.OnSurfaceVariant) },
                singleLine = true,
                shape = TvShapes.Pill,
                modifier = Modifier.width(260.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TvColors.OnSurface,
                    unfocusedTextColor = TvColors.OnSurface,
                    focusedBorderColor = TvColors.Primary,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = TvColors.SurfaceHigh,
                    unfocusedContainerColor = TvColors.SurfaceHigh
                )
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (filteredChannels.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(TvShapes.Large)
                    .background(TvColors.Surface),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No hay canales para este filtro.",
                    color = TvColors.OnSurfaceVariant,
                    fontSize = 18.sp
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filteredChannels, key = { it.id }) { channel ->
                    ChannelCard(
                        channel = channel,
                        onClick = { onOpenChannel(channel) },
                        onLongClick = {
                            scope.launch {
                                repository.setFavorite(channel.id, !channel.isFavorite)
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
private fun ChannelCard(
    channel: ChannelEntity,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Card(
        onClick = onClick,
        onLongClick = onLongClick,
        colors = CardDefaults.colors(containerColor = TvColors.Surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!channel.logoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = channel.logoUrl,
                        contentDescription = channel.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(TvShapes.Medium)
                            .background(TvColors.SurfaceHigh)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(TvShapes.Medium)
                            .background(TvColors.PrimaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = channel.name.take(2).uppercase(),
                            color = TvColors.OnPrimaryContainer,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(TvShapes.Pill)
                        .background(if (channel.isFavorite) TvColors.PausedBg else TvColors.SurfaceHighest),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (channel.isFavorite) "★" else "☆",
                        color = if (channel.isFavorite) TvColors.Paused else TvColors.OnSurfaceVariant,
                        fontSize = 16.sp
                    )
                }
            }

            Column {
                Text(
                    text = channel.name,
                    color = TvColors.OnSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = channel.groupTitle,
                    color = TvColors.OnSurfaceVariant,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
