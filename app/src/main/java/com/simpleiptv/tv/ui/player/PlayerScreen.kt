package com.simpleiptv.tv.ui.player

import android.view.KeyEvent
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.OutlinedButtonDefaults
import androidx.tv.material3.Text
import com.simpleiptv.tv.data.preferences.LastPlayback
import com.simpleiptv.tv.data.preferences.UserPreferences
import com.simpleiptv.tv.data.repository.PlaylistRepository
import com.simpleiptv.tv.player.PlayerController
import com.simpleiptv.tv.ui.theme.TvColors
import com.simpleiptv.tv.ui.theme.TvShapes
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
@ExperimentalTvMaterial3Api
@Composable
fun PlayerScreen(
    channelId: Long,
    fallbackUrl: String?,
    fallbackName: String?,
    fallbackGroup: String?,
    fallbackPlaylistName: String?,
    repository: PlaylistRepository,
    preferences: UserPreferences,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    val channelFlow = remember(channelId) { repository.observeChannel(channelId) }
    val channel by channelFlow.collectAsState(initial = null)
    val audioNormPref by preferences.audioNormalizationEnabled.collectAsState(initial = true)

    var controller by remember { mutableStateOf<PlayerController?>(null) }
    var osdVisible by remember { mutableStateOf(true) }
    var osdInteractionTick by remember { mutableLongStateOf(0L) }
    val playPauseFocus = remember { FocusRequester() }
    val rootFocus = remember { FocusRequester() }

    val displayName = channel?.name ?: fallbackName ?: "Transmisión"
    val displayGroup = channel?.groupTitle ?: fallbackGroup ?: "Sin categoría"
    val displayUrl = channel?.url ?: fallbackUrl
    val displayPlaylistName = fallbackPlaylistName ?: "Lista local"

    // Mantener pantalla encendida durante la reproducción
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    // Crear y liberar PlayerController
    DisposableEffect(context) {
        val created = PlayerController(context = context, initialAudioNorm = audioNormPref)
        controller = created
        onDispose {
            val pos = created.currentPositionMs()
            scope.launch { preferences.updateLastPosition(pos) }
            created.release()
            controller = null
        }
    }

    // Sincronizar preferencia de normalización de audio en tiempo real
    LaunchedEffect(audioNormPref, controller) {
        controller?.setAudioNormalization(audioNormPref)
    }

    // Cargar canal y guardar como última transmisión
    LaunchedEffect(displayUrl, controller) {
        val url = displayUrl ?: return@LaunchedEffect
        val ctrl = controller ?: return@LaunchedEffect
        val resolvedChannel = repository.getChannel(channelId)
        val playlistName = resolvedChannel?.let { repository.getPlaylist(it.playlistId)?.name }
            ?: displayPlaylistName
        val last = preferences.lastPlayback.first()
        val startPos = if (last != null && last.channelId == channelId && last.positionMs > 0L) {
            last.positionMs
        } else {
            0L
        }

        ctrl.playUrl(url, startPositionMs = startPos)
        preferences.saveLastPlayback(
            LastPlayback(
                channelId = channelId,
                playlistId = resolvedChannel?.playlistId ?: 0L,
                channelName = resolvedChannel?.name ?: displayName,
                channelUrl = url,
                channelGroup = resolvedChannel?.groupTitle ?: displayGroup,
                channelLogo = resolvedChannel?.logoUrl,
                playlistName = playlistName,
                positionMs = startPos
            )
        )
    }

    // Actualización periódica de progreso
    LaunchedEffect(controller) {
        while (true) {
            delay(1000L)
            controller?.syncProgress()
        }
    }

    // Foco inicial al abrir o cerrar el OSD
    LaunchedEffect(osdVisible) {
        if (osdVisible) {
            playPauseFocus.requestFocus()
        } else {
            rootFocus.requestFocus()
        }
    }

    // Auto-ocultar OSD tras 4 segundos sin robar el foco al interactuar
    LaunchedEffect(osdVisible, osdInteractionTick) {
        if (osdVisible) {
            delay(4000L)
            osdVisible = false
        }
    }

    val state = controller?.uiState?.collectAsState()?.value

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocus)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                    val code = keyEvent.nativeKeyEvent.keyCode
                    if (!osdVisible && code != KeyEvent.KEYCODE_BACK) {
                        osdVisible = true
                        osdInteractionTick++
                        return@onPreviewKeyEvent true
                    }
                    if (osdVisible && code == KeyEvent.KEYCODE_BACK) {
                        osdVisible = false
                        return@onPreviewKeyEvent true
                    }
                    if (code == KeyEvent.KEYCODE_DPAD_LEFT ||
                        code == KeyEvent.KEYCODE_DPAD_RIGHT ||
                        code == KeyEvent.KEYCODE_DPAD_UP ||
                        code == KeyEvent.KEYCODE_DPAD_DOWN
                    ) {
                        osdInteractionTick++
                    }
                }
                false
            }
    ) {
        // Superficie de video Media3 ExoPlayer
        controller?.let { ctrl ->
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        isFocusable = false
                        isFocusableInTouchMode = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        player = ctrl.player
                    }
                },
                update = { viewRef ->
                    if (viewRef.player !== ctrl.player) {
                        viewRef.player = ctrl.player
                    }
                }
            )
        }

        // Indicador de buffering o error centrado
        if (state?.isBuffering == true && state.errorMessage == null) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = TvColors.Primary
            )
        }

        state?.errorMessage?.let { err ->
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(TvShapes.Medium)
                    .background(TvColors.LiveBg)
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                Text(text = err, color = TvColors.Live, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // OSD Superior e Inferior
        AnimatedVisibility(
            visible = osdVisible,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // OSD Superior
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xE606080C), Color.Transparent)
                            )
                        )
                        .padding(horizontal = 44.dp, vertical = 34.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        Text(
                            text = displayName,
                            color = TvColors.OnSurface,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$displayGroup · $displayPlaylistName",
                            color = TvColors.OnSurfaceVariant,
                            fontSize = 15.sp
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val isPaused = state?.isPlaying == false && state.isBuffering.not()
                        StatusPill(
                            text = when {
                                isPaused -> "PAUSADO"
                                state?.isLive == true -> "EN VIVO"
                                else -> "REPRODUCIENDO"
                            },
                            textColor = if (isPaused) TvColors.Paused else TvColors.Live,
                            bgColor = if (isPaused) TvColors.PausedBg else TvColors.LiveBg
                        )
                        StatusPill(
                            text = state?.decoderLabel ?: "HW",
                            textColor = TvColors.Hw,
                            bgColor = TvColors.HwBg
                        )
                        StatusPill(
                            text = if (state?.audioNormalized != false) "NORM ON" else "NORM OFF",
                            textColor = if (state?.audioNormalized != false) TvColors.OnPrimaryContainer else TvColors.OnSurfaceVariant,
                            bgColor = if (state?.audioNormalized != false) TvColors.PrimaryContainer else TvColors.SurfaceHighest
                        )
                    }
                }

                // OSD Inferior
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color(0xF206080C))
                            )
                        )
                        .padding(horizontal = 44.dp, vertical = 34.dp)
                ) {
                    val progress = if (state != null && state.durationMs > 0L) {
                        (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
                    } else {
                        1f
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(TvShapes.Pill),
                        color = TvColors.Primary,
                        trackColor = TvColors.SurfaceHighest
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Button(
                                onClick = {
                                    controller?.togglePlayPause()
                                    osdInteractionTick++
                                },
                                modifier = Modifier.focusRequester(playPauseFocus),
                                colors = ButtonDefaults.colors(
                                    containerColor = TvColors.Primary,
                                    contentColor = TvColors.OnPrimary,
                                    focusedContainerColor = TvColors.OnPrimaryContainer,
                                    focusedContentColor = TvColors.OnPrimary
                                )
                            ) {
                                Text(
                                    text = if (state?.isPlaying == true) "Pausar" else "Reanudar",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            val normOn = state?.audioNormalized ?: audioNormPref
                            Button(
                                onClick = {
                                    val next = !normOn
                                    controller?.setAudioNormalization(next)
                                    scope.launch { preferences.setAudioNormalizationEnabled(next) }
                                    osdInteractionTick++
                                },
                                colors = ButtonDefaults.colors(
                                    containerColor = if (normOn) TvColors.Primary else TvColors.SurfaceHigh,
                                    contentColor = if (normOn) TvColors.OnPrimary else TvColors.OnSurface,
                                    focusedContainerColor = if (normOn) TvColors.OnPrimaryContainer else TvColors.OnSurface,
                                    focusedContentColor = if (normOn) TvColors.OnPrimary else TvColors.Background
                                )
                            ) {
                                Text(
                                    text = if (normOn) "Audio Normalizado: ON" else "Audio Normalizado: OFF",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            channel?.let { ch ->
                                OutlinedButton(
                                    onClick = {
                                        scope.launch { repository.setFavorite(ch.id, !ch.isFavorite) }
                                        osdInteractionTick++
                                    },
                                    colors = OutlinedButtonDefaults.colors(
                                        contentColor = if (ch.isFavorite) TvColors.Paused else TvColors.OnSurface,
                                        focusedContainerColor = if (ch.isFavorite) TvColors.Paused else TvColors.OnSurface,
                                        focusedContentColor = if (ch.isFavorite) TvColors.PausedBg else TvColors.Background
                                    )
                                ) {
                                    Text(
                                        text = if (ch.isFavorite) "★ Favorito" else "☆ Favorito",
                                        fontSize = 16.sp
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = onBack,
                            colors = OutlinedButtonDefaults.colors(
                                contentColor = TvColors.OnSurface,
                                focusedContainerColor = TvColors.OnSurface,
                                focusedContentColor = TvColors.Background
                            )
                        ) {
                            Text(
                                text = "Cambiar canal",
                                fontSize = 16.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@ExperimentalTvMaterial3Api
@Composable
private fun StatusPill(text: String, textColor: Color, bgColor: Color) {
    Box(
        modifier = Modifier
            .clip(TvShapes.Pill)
            .background(bgColor)
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
