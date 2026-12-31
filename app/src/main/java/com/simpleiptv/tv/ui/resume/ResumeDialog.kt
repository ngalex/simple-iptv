package com.simpleiptv.tv.ui.resume

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.OutlinedButtonDefaults
import androidx.tv.material3.Text
import com.simpleiptv.tv.data.preferences.LastPlayback
import com.simpleiptv.tv.ui.theme.TvColors
import com.simpleiptv.tv.ui.theme.TvShapes

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun ResumeDialog(
    lastPlayback: LastPlayback,
    onContinue: () -> Unit,
    onGoToPlaylists: () -> Unit
) {
    val continueFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        continueFocus.requestFocus()
    }

    Dialog(
        onDismissRequest = onGoToPlaylists,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x99000000)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.68f)
                    .clip(TvShapes.ExtraLarge)
                    .background(TvColors.SurfaceHigh)
                    .padding(36.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(TvShapes.Pill)
                        .background(TvColors.PrimaryContainer)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "ÚLTIMA TRANSMISIÓN",
                        color = TvColors.OnPrimaryContainer,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "¿Deseas continuar viendo?",
                    color = TvColors.OnSurface,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Podés retomar la última señal reproducida o ir a tus listas locales.",
                    color = TvColors.OnSurfaceVariant,
                    fontSize = 16.sp
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(TvShapes.Large)
                        .background(TvColors.SurfaceLow)
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(TvShapes.Medium)
                            .background(TvColors.PrimaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = lastPlayback.channelName.take(2).uppercase(),
                            color = TvColors.OnPrimaryContainer,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Spacer(modifier = Modifier.width(18.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = lastPlayback.channelName,
                            color = TvColors.OnSurface,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${lastPlayback.channelGroup} · Lista: ${lastPlayback.playlistName}",
                            color = TvColors.OnSurfaceVariant,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Button(
                        onClick = onContinue,
                        modifier = Modifier.focusRequester(continueFocus),
                        colors = ButtonDefaults.colors(
                            containerColor = TvColors.Primary,
                            contentColor = TvColors.OnPrimary,
                            focusedContainerColor = TvColors.OnPrimaryContainer,
                            focusedContentColor = TvColors.OnPrimary
                        )
                    ) {
                        Text(
                            text = "Continuar viendo",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = onGoToPlaylists,
                        colors = OutlinedButtonDefaults.colors(
                            contentColor = TvColors.OnSurface,
                            focusedContainerColor = TvColors.OnSurface,
                            focusedContentColor = TvColors.Background
                        )
                    ) {
                        Text(
                            text = "Ir a listas",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
