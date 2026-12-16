package com.cart3r.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.cart3r.data.repository.CinemetaMediaRepository
import com.cart3r.domain.model.Media
import com.cart3r.domain.model.MediaType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val isTv = packageManager.hasSystemFeature("android.software.leanback")
        setContent { Cart3rApp(isTv = isTv) }
    }
}

private val Cart3rColors = darkColorScheme(
    primary = Color(0xFF3488F5),
    secondary = Color(0xFF55C7F2),
    background = Color(0xFF080B12),
    surface = Color(0xFF0D1727),
    surfaceVariant = Color(0xFF1B2B43),
    onPrimary = Color(0xFF071326),
    onBackground = Color(0xFFF3F5FA),
    onSurface = Color(0xFFF3F5FA)
)

@Composable
private fun Cart3rApp(isTv: Boolean) {
    val repository = remember { CinemetaMediaRepository() }
    var catalog by remember { mutableStateOf<List<Media>>(emptyList()) }
    var activeTab by rememberSaveable { mutableStateOf("Início") }
    var query by rememberSaveable { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var selectedMedia by remember { mutableStateOf<Media?>(null) }
    var detailedMedia by remember { mutableStateOf<Media?>(null) }
    var isLoadingDetails by remember { mutableStateOf(false) }

    LaunchedEffect(query, activeTab) {
        if (activeTab == "Minha lista") {
            catalog = emptyList()
            errorMessage = null
            isLoading = false
            return@LaunchedEffect
        }

        if (query.isNotBlank()) delay(350)
        isLoading = true
        errorMessage = null
        try {
            val type = when (activeTab) {
                "Filmes" -> MediaType.MOVIE
                "Séries" -> MediaType.SERIES
                else -> null
            }
            catalog = if (query.isBlank()) {
                repository.getFeatured().let { items ->
                    if (type == null) items else items.filter { it.type == type }
                }
            } else {
                repository.search(query, type)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            errorMessage = error.message ?: "Não foi possível carregar o catálogo."
            catalog = emptyList()
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(selectedMedia?.id?.value) {
        val selected = selectedMedia ?: return@LaunchedEffect
        detailedMedia = selected
        isLoadingDetails = true
        try {
            detailedMedia = repository.getById(selected.id) ?: selected
        } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
            detailedMedia = selected
        } finally {
            isLoadingDetails = false
        }
    }

    MaterialTheme(colorScheme = Cart3rColors) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            if (isTv) {
                TvHome(
                    catalog = catalog,
                    query = query,
                    onQueryChange = { query = it },
                    activeTab = activeTab,
                    onTabChange = { activeTab = it },
                    statusMessage = statusMessage(isLoading, errorMessage, activeTab),
                    onMediaClick = { selectedMedia = it }
                )
            } else {
                MobileHome(
                    catalog = catalog,
                    query = query,
                    onQueryChange = { query = it },
                    activeTab = activeTab,
                    onTabChange = { activeTab = it },
                    statusMessage = statusMessage(isLoading, errorMessage, activeTab),
                    onMediaClick = { selectedMedia = it }
                )
            }

            val details = detailedMedia
            if (selectedMedia != null && details != null) {
                AlertDialog(
                    onDismissRequest = { selectedMedia = null },
                    title = { Text(details.title) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("${details.type} • ${details.releaseYear ?: "Ano não informado"}")
                            if (details.genres.isNotEmpty()) Text(details.genres.joinToString(" • "))
                            Text(details.synopsis.ifBlank { "Sem sinopse disponível." })
                            if (isLoadingDetails) Text("Atualizando detalhes…")
                            Text("Metadados fornecidos pela Cinemeta. Este catálogo não fornece vídeo para reprodução.")
                        }
                    },
                    confirmButton = {
                        Button(onClick = { selectedMedia = null }) {
                            Text("Fechar")
                        }
                    }
                )
            }
        }
    }
}

private fun statusMessage(isLoading: Boolean, error: String?, tab: String): String? = when {
    isLoading -> "Carregando catálogo online…"
    error != null -> "Falha ao consultar Cinemeta: $error"
    tab == "Minha lista" -> "Favoritos locais ainda não foram habilitados."
    else -> null
}

@Composable
private fun MobileHome(
    catalog: List<Media>,
    query: String,
    onQueryChange: (String) -> Unit,
    activeTab: String,
    onTabChange: (String) -> Unit,
    statusMessage: String?,
    onMediaClick: (Media) -> Unit
) {
    val tabs = listOf("Início", "Filmes", "Séries", "Minha lista")

    Column(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "CART3R",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black
            )
            Text("Filmes e séries • catálogo Cinemeta", color = Color(0xFFABB6C7))
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Buscar filmes e séries") }
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(tabs) { tab ->
                        Button(onClick = { onTabChange(tab) }) { Text(tab) }
                    }
                }
            }
            item {
                Column(Modifier.padding(horizontal = 18.dp)) {
                    Text(
                        if (activeTab == "Início") "Destaques" else activeTab,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        statusMessage ?: "Resultados do catálogo público",
                        color = Color(0xFFABB6C7),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            items(catalog, key = { it.id.value }) { media ->
                MediaRowCard(media = media, onClick = { onMediaClick(media) })
            }
            if (catalog.isEmpty() && statusMessage == null) {
                item {
                    Text(
                        "Nenhum resultado encontrado.",
                        modifier = Modifier.padding(horizontal = 18.dp),
                        color = Color(0xFFABB6C7)
                    )
                }
            }
        }

        NavigationBar(containerColor = Color(0xFF0D1727)) {
            tabs.forEach { tab ->
                NavigationBarItem(
                    selected = activeTab == tab,
                    onClick = { onTabChange(tab) },
                    icon = {},
                    label = { Text(tab) }
                )
            }
        }
    }
}

@Composable
private fun TvHome(
    catalog: List<Media>,
    query: String,
    onQueryChange: (String) -> Unit,
    activeTab: String,
    onTabChange: (String) -> Unit,
    statusMessage: String?,
    onMediaClick: (Media) -> Unit
) {
    val tabs = listOf("Início", "Filmes", "Séries", "Minha lista")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 48.dp, vertical = 36.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("CART3R", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black)
                    Text("Catálogo online • Android TV", color = Color(0xFFABB6C7))
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.width(360.dp),
                    singleLine = true,
                    label = { Text("Buscar") }
                )
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(tabs) { tab ->
                    Button(onClick = { onTabChange(tab) }) { Text(tab) }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    if (activeTab == "Início") "Continue explorando" else activeTab,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                statusMessage?.let { Text(it, color = Color(0xFFABB6C7)) }
            }
        }
        items(catalog, key = { it.id.value }) { media ->
            TvMediaCard(media = media, onClick = { onMediaClick(media) })
        }
        if (catalog.isEmpty() && statusMessage == null) {
            item { Text("Nenhum item nesta seção.", color = Color(0xFFABB6C7)) }
        }
    }
}

@Composable
private fun MediaRowCard(media: Media, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Poster(media = media, width = 104.dp, height = 142.dp)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(media.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("${media.type} • ${media.releaseYear ?: "Ano não informado"}", color = Color(0xFFABB6C7))
                Text(media.synopsis, color = Color(0xFFD1D7E1), maxLines = 3)
            }
        }
    }
}

@Composable
private fun TvMediaCard(media: Media, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .focusable(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            Poster(media = media, width = 150.dp, height = 190.dp)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(media.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("${media.type} • ${media.releaseYear ?: "Ano não informado"}", color = Color(0xFFABB6C7))
                Text(media.synopsis, style = MaterialTheme.typography.bodyLarge, maxLines = 3)
                Text("OK para detalhes", color = MaterialTheme.colorScheme.secondary)
            }
        }
    }
}

@Composable
private fun Poster(media: Media, width: Dp, height: Dp) {
    val shape = RoundedCornerShape(14.dp)
    if (media.posterUrl.isNullOrBlank()) {
        Box(
            modifier = Modifier
                .width(width)
                .height(height)
                .clip(shape)
                .background(Color(0xFF273348))
                .padding(12.dp)
        ) {
            Text(media.type.name, color = Color(0xFFDAE4F5), style = MaterialTheme.typography.labelMedium)
        }
    } else {
        AsyncImage(
            model = media.posterUrl,
            contentDescription = "Pôster de ${media.title}",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(width)
                .height(height)
                .clip(shape)
        )
    }
}
