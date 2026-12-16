package com.cart3r.android

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.cart3r.data.playlist.PlaylistEntry

@Composable
internal fun M3uSourcesScreen(
    playlistUrl: String,
    onPlaylistUrlChange: (String) -> Unit,
    isLoading: Boolean,
    status: String?,
    entries: List<PlaylistEntry>,
    onLoad: () -> Unit,
    onBack: () -> Unit,
    onPlay: (PlaylistEntry) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onBack) { Text("Voltar") }
            Text("Fontes de vídeo", style = MaterialTheme.typography.headlineSmall)
        }
        Text(
            "Cole a URL HTTPS de uma playlist M3U fornecida pelo seu serviço autorizado.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = playlistUrl,
            onValueChange = onPlaylistUrlChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("URL da playlist M3U (HTTPS)") }
        )
        Button(onClick = onLoad, enabled = !isLoading && playlistUrl.isNotBlank()) {
            Text(if (isLoading) "Carregando…" else "Carregar playlist")
        }
        status?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(entries, key = { it.id }) { entry ->
                Card(
                    onClick = { onPlay(entry) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Text(entry.title, style = MaterialTheme.typography.titleMedium)
                        entry.groupTitle?.let {
                            Text(it, color = MaterialTheme.colorScheme.secondary)
                        }
                        Text("Toque para reproduzir", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
internal fun Cart3rPlaybackDialog(
    entry: PlaylistEntry,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val player = remember(entry.streamUrl) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(entry.streamUrl))
            playWhenReady = true
            prepare()
        }
    }

    DisposableEffect(player) {
        onDispose { player.release() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize().padding(18.dp),
            color = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        entry.title,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Button(onClick = onDismiss) { Text("Fechar") }
                }
                AndroidView(
                    factory = { viewContext ->
                        PlayerView(viewContext).apply {
                            this.player = player
                            useController = true
                        }
                    },
                    update = { it.player = player },
                    modifier = Modifier.fillMaxWidth().weight(1f)
                )
                Spacer(Modifier.height(2.dp))
            }
        }
    }
}
