package com.cart3r.desktop

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment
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
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import javax.imageio.ImageIO
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.cart3r.data.playlist.M3uPlaylistRepository
import com.cart3r.data.playlist.PlaylistEntry
import com.cart3r.data.repository.CinemetaMediaRepository
import com.cart3r.domain.model.CatalogKind
import com.cart3r.domain.model.Media
import com.cart3r.domain.model.MediaType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException

fun main() = application {
    val repository = remember { CinemetaMediaRepository() }
    val playlistRepository = remember { M3uPlaylistRepository() }
    val scope = rememberCoroutineScope()

    var catalog by remember { mutableStateOf<List<Media>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var activeTab by remember { mutableStateOf("Início") }
    var selectedCatalog by remember { mutableStateOf(CatalogKind.POPULAR) }
    var selectedGenre by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<Media?>(null) }
    var selectedDetails by remember { mutableStateOf<Media?>(null) }

    var playlistUrl by remember { mutableStateOf("") }
    var playlistEntries by remember { mutableStateOf<List<PlaylistEntry>>(emptyList()) }
    var isPlaylistLoading by remember { mutableStateOf(false) }
    var playlistStatus by remember { mutableStateOf<String?>(null) }

    Window(onCloseRequest = ::exitApplication, title = "CART3R Desktop") {
        LaunchedEffect(query, activeTab, selectedCatalog, selectedGenre) {
            if (activeTab == "Fontes" || activeTab == "Minha lista") {
                catalog = emptyList()
                errorMessage = null
                isLoading = false
                return@LaunchedEffect
            }

            if (query.isNotBlank()) kotlinx.coroutines.delay(350)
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
                        modifier = Modifier.width(205.dp).padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("CART3R", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                        Text("Filmes e séries", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        listOf("Início", "Filmes", "Séries", "Fontes", "Minha lista").forEach { tab ->
                            Button(
                                onClick = {
                                    activeTab = tab
                                    if (tab == "Fontes") {
                                        selected = null
                                        selectedDetails = null
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (activeTab == tab) "✓ $tab" else tab)
                            }
                        }
                    }

                    if (activeTab == "Fontes") {
                        DesktopSourcesPanel(
                            playlistUrl = playlistUrl,
                            onPlaylistUrlChange = { playlistUrl = it },
                            isLoading = isPlaylistLoading,
                            status = playlistStatus,
                            entries = playlistEntries,
                            onLoad = {
                                scope.launch {
                                    isPlaylistLoading = true
                                    playlistStatus = "Consultando a playlist…"
                                    try {
                                        playlistEntries = playlistRepository.load(playlistUrl)
                                        playlistStatus = if (playlistEntries.isEmpty()) {
                                            "A playlist foi carregada, mas não contém links HTTPS compatíveis."
                                        } else {
                                            "${playlistEntries.size} itens prontos para reprodução."
                                        }
                                    } catch (cancelled: CancellationException) {
                                        throw cancelled
                                    } catch (error: Exception) {
                                        playlistEntries = emptyList()
                                        playlistStatus = error.message ?: "Falha ao carregar a playlist."
                                    } finally {
                                        isPlaylistLoading = false
                                    }
                                }
                            },
                            onPlay = { entry ->
                                playlistStatus = launchInVlc(entry.streamUrl)
                                    ?: "Reprodução enviada ao VLC: ${entry.title}"
                            },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Column(
                            modifier = Modifier.weight(1f).padding(26.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                when (activeTab) {
                                    "Filmes" -> "Filmes"
                                    "Séries" -> "Séries"
                                    "Minha lista" -> "Minha lista"
                                    else -> "Descobrir"
                                },
                                style = MaterialTheme.typography.headlineLarge
                            )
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

                            Text(
                                when {
                                    isLoading -> "Consultando Cinemeta…"
                                    errorMessage != null -> "Falha: $errorMessage"
                                    activeTab == "Minha lista" -> "Favoritos ainda não foram habilitados."
                                    else -> "${catalog.size} resultados"
                                },
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(catalog, key = { it.id.value }) { media ->
                                    DesktopMediaCard(media = media, onClick = { selected = media })
                                }
                            }
                        }

                        selectedDetails?.let { media ->
                            Column(
                                modifier = Modifier.width(310.dp).padding(22.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Detalhes", style = MaterialTheme.typography.titleLarge)
                                if (!media.backdropUrl.isNullOrBlank()) {
                                    RemotePoster(
                                        url = media.backdropUrl,
                                        contentDescription = "Imagem de ${media.title}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxWidth().height(150.dp)
                                    )
                                }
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
                                Text("Para assistir, conecte uma fonte de vídeo autorizada na seção Fontes.")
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
}

@Composable
private fun DesktopMediaCard(media: Media, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!media.posterUrl.isNullOrBlank()) {
                RemotePoster(
                    url = media.posterUrl,
                    contentDescription = "Pôster de ${media.title}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.width(88.dp).height(126.dp)
                )
            } else {
                Surface(
                    modifier = Modifier.width(88.dp).height(126.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.Center) {
                        Text(media.type.name)
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(media.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("${media.type} • ${media.releaseYear ?: "Ano não informado"}")
                if (media.genres.isNotEmpty()) Text(media.genres.joinToString(" • "))
                media.rating?.let { Text("IMDb: %.1f/10".format(it)) }
                Text(media.synopsis, maxLines = 3)
                Text("Clique para ver detalhes", color = MaterialTheme.colorScheme.secondary)
            }
        }
    }
}


@Composable
private fun RemotePoster(
    url: String?,
    contentDescription: String,
    contentScale: ContentScale,
    modifier: Modifier
) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = url) {
        value = withContext(Dispatchers.IO) {
            url?.let(::loadSecurePoster)
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap!!,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Surface(
            modifier = modifier,
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("CART3R", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun loadSecurePoster(rawUrl: String): ImageBitmap? {
    val uri = runCatching { URI(rawUrl) }.getOrNull() ?: return null
    if (!uri.scheme.equals("https", ignoreCase = true) || uri.host.isNullOrBlank()) return null

    val connection = runCatching { URL(rawUrl).openConnection() as HttpURLConnection }.getOrNull()
        ?: return null

    return try {
        connection.connectTimeout = 8_000
        connection.readTimeout = 8_000
        connection.instanceFollowRedirects = false
        connection.setRequestProperty("User-Agent", "CART3R/0.3.1")
        if (connection.responseCode !in 200..299) return null
        val declaredLength = connection.contentLengthLong
        if (declaredLength > MAX_POSTER_BYTES) return null

        val output = ByteArrayOutputStream()
        connection.inputStream.use { input ->
            val buffer = ByteArray(8 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                if (output.size() + count > MAX_POSTER_BYTES) return null
                output.write(buffer, 0, count)
            }
        }

        val image = ImageIO.read(output.toByteArray().inputStream()) ?: return null
        if (image.width <= 0 || image.height <= 0 || image.width.toLong() * image.height > MAX_POSTER_PIXELS) {
            return null
        }
        image.toComposeImageBitmap()
    } catch (_: Exception) {
        null
    } finally {
        connection.disconnect()
    }
}

private const val MAX_POSTER_BYTES = 4 * 1024 * 1024
private const val MAX_POSTER_PIXELS = 20_000_000L

private fun launchInVlc(streamUrl: String): String? {
    if (!streamUrl.startsWith("https://", ignoreCase = true)) {
        return "Por segurança, somente streams HTTPS podem ser abertos."
    }

    val candidates = buildList {
        System.getenv("ProgramFiles")?.let { add(File(it, "VideoLAN/VLC/vlc.exe").absolutePath) }
        System.getenv("ProgramFiles(x86)")?.let { add(File(it, "VideoLAN/VLC/vlc.exe").absolutePath) }
        add("C:\\Program Files\\VideoLAN\\VLC\\vlc.exe")
        add("C:\\Program Files (x86)\\VideoLAN\\VLC\\vlc.exe")
        add("/Applications/VLC.app/Contents/MacOS/VLC")
        add("vlc")
    }
    val executable = candidates.firstOrNull { it == "vlc" || File(it).isFile } ?: "vlc"

    return try {
        ProcessBuilder(executable, "--no-video-title-show", streamUrl).start()
        null
    } catch (_: IOException) {
        "VLC não encontrado. Instale o VLC Player (https://www.videolan.org/vlc/) e tente novamente."
    } catch (error: Exception) {
        error.message ?: "Não foi possível iniciar o VLC."
    }
}
