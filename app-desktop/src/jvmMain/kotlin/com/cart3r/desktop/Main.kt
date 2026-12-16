package com.cart3r.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.cart3r.data.repository.CinemetaMediaRepository
import com.cart3r.domain.model.CatalogKind
import com.cart3r.domain.model.Media
import com.cart3r.domain.model.MediaType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

fun main() = application {
    val repository = remember { CinemetaMediaRepository() }
    var catalog by remember { mutableStateOf<List<Media>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var activeTab by remember { mutableStateOf("Início") }
    var selectedCatalog by remember { mutableStateOf(CatalogKind.POPULAR) }
    var selectedGenre by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<Media?>(null) }
    var selectedDetails by remember { mutableStateOf<Media?>(null) }

    Window(onCloseRequest = ::exitApplication, title = "CART3R Desktop") {
        LaunchedEffect(query, activeTab, selectedCatalog, selectedGenre) {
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
                val genreOrYear = if (selectedCatalog == CatalogKind.NEW_RELEASES) {
                    java.time.Year.now().value.toString()
                } else {
                    selectedGenre
                }
                catalog = if (query.isNotBlank()) {
                    repository.search(query, type)
                } else if (type != null) {
                    repository.getCatalog(type, selectedCatalog, genreOrYear)
                } else if (selectedCatalog == CatalogKind.POPULAR && selectedGenre == null) {
                    repository.getFeatured()
                } else {
                    listOf(MediaType.MOVIE, MediaType.SERIES)
                        .flatMap { repository.getCatalog(it, selectedCatalog, genreOrYear) }
                }
            } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
                catalog = emptyList()
                errorMessage = error.message ?: "Não foi possível consultar o catálogo."
            } finally {
                isLoading = false
            }
        }

        LaunchedEffect(selected?.id?.value) {
            val item = selected ?: return@LaunchedEffect
            selectedDetails = item
            try {
                selectedDetails = repository.getById(item.id) ?: item
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                selectedDetails = item
            }
        }

        MaterialTheme {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Row(Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier.width(220.dp).padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("CART3R", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                        Text("Filmes e séries", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        listOf("Início", "Filmes", "Séries", "Minha lista").forEach { tab ->
                            Button(onClick = { activeTab = tab }, modifier = Modifier.fillMaxWidth()) {
                                Text(tab)
                            }
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f).padding(28.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Text("Catálogo online", style = MaterialTheme.typography.headlineLarge)
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text("Buscar no catálogo") }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                CatalogKind.POPULAR to "Populares",
                                CatalogKind.NEW_RELEASES to "Lançamentos",
                                CatalogKind.TOP_RATED to "Mais avaliados"
                            ).forEach { (kind, label) ->
                                Button(onClick = { selectedCatalog = kind }) {
                                    Text(if (selectedCatalog == kind) "✓ $label" else label)
                                }
                            }
                        }
                        if (selectedCatalog != CatalogKind.NEW_RELEASES) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Action", "Comedy", "Crime", "Drama", "Fantasy", "Horror", "Mystery", "Romance", "Sci-Fi").forEach { genre ->
                                    Button(onClick = { selectedGenre = if (selectedGenre == genre) null else genre }) {
                                        Text(if (selectedGenre == genre) "✓ $genre" else genre)
                                    }
                                }
                            }
                        } else {
                            Text("Lançamentos de ${java.time.Year.now().value}")
                        }
                        val status = when {
                            isLoading -> "Consultando Cinemeta…"
                            errorMessage != null -> "Falha ao consultar Cinemeta: $errorMessage"
                            activeTab == "Minha lista" -> "Favoritos locais ainda não foram habilitados."
                            else -> "${catalog.size} resultado(s)"
                        }
                        Text(status, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(catalog, key = { it.id.value }) { media ->
                                Card(
                                    onClick = { selected = media },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.fillMaxWidth().padding(18.dp)) {
                                        Text(media.title, style = MaterialTheme.typography.titleLarge)
                                        Text("${media.type} • ${media.releaseYear ?: "Ano não informado"}")
                                        if (media.genres.isNotEmpty()) {
                                            Text(media.genres.joinToString(" • "))
                                        }
                                        Text(media.synopsis, maxLines = 3)
                                    }
                                }
                            }
                        }
                    }
                    selectedDetails?.let { media ->
                        Column(
                            modifier = Modifier.width(320.dp).padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Detalhes", style = MaterialTheme.typography.titleLarge)
                            Text(media.title, style = MaterialTheme.typography.headlineSmall)
                            Text("${media.type} • ${media.releaseYear ?: "Ano não informado"}")
                            if (media.genres.isNotEmpty()) Text(media.genres.joinToString(" • "))
                            media.rating?.let { Text("IMDb: %.1f/10".format(it)) }
                            media.runtime?.let { Text("Duração: $it") }
                            media.country?.let { Text("País: $it") }
                            if (media.directors.isNotEmpty()) Text("Direção: ${media.directors.joinToString(", ")}")
                            if (media.cast.isNotEmpty()) Text("Elenco: ${media.cast.take(8).joinToString(", ")}")
                            Text(media.synopsis)
                            if (media.episodes.isNotEmpty()) {
                                Text("Episódios", style = MaterialTheme.typography.titleMedium)
                                media.episodes.take(20).forEach { episode ->
                                    val seasonLabel = episode.season?.let { "T$it" } ?: "Especial"
                                    val numberLabel = episode.number?.let { "E$it" } ?: ""
                                    Text("$seasonLabel $numberLabel • ${episode.title}")
                                }
                            }
                            Text("A Cinemeta fornece metadados, não links de vídeo.")
                            Button(onClick = { selected = null; selectedDetails = null }) {
                                Text("Fechar")
                            }
                        }
                    }
                }
            }
        }
    }
}
