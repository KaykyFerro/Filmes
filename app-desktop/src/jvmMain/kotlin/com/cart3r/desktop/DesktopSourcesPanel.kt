package com.cart3r.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cart3r.data.playlist.PlaylistEntry

@Composable
internal fun DesktopSourcesPanel(
    playlistUrl: String,
    onPlaylistUrlChange: (String) -> Unit,
    isLoading: Boolean,
    status: String?,
    entries: List<PlaylistEntry>,
    onLoad: () -> Unit,
    onPlay: (PlaylistEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Fontes de vídeo", style = MaterialTheme.typography.headlineLarge)
        Text(
            "Cole a URL HTTPS de uma playlist M3U emitida por um serviço que você tem autorização para usar.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = playlistUrl,
                onValueChange = onPlaylistUrlChange,
                modifier = Modifier.weight(1f),
                singleLine = true,
                label = { Text("URL da playlist M3U (HTTPS)") }
            )
            Button(
                onClick = onLoad,
                enabled = !isLoading && playlistUrl.isNotBlank()
            ) {
                Text(if (isLoading) "Carregando…" else "Carregar")
            }
        }
        status?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(entries, key = { it.id }) { entry ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(entry.title, style = MaterialTheme.typography.titleMedium)
                            entry.groupTitle?.let {
                                Text(it, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                        Button(onClick = { onPlay(entry) }) { Text("Assistir") }
                    }
                }
            }
        }
    }
}
