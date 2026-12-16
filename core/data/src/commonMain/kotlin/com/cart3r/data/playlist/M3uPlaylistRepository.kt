package com.cart3r.data.playlist

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.nio.charset.StandardCharsets

data class PlaylistEntry(
    val id: String,
    val title: String,
    val groupTitle: String?,
    val logoUrl: String?,
    val streamUrl: String
)

/**
 * Loads user-provided M3U playlists over HTTPS.
 *
 * The caller must supply a playlist URL issued by a provider they are allowed to use.
 * This adapter does not discover credentials or bypass provider authentication.
 */
class M3uPlaylistRepository(
    private val maxBytes: Int = MAX_PLAYLIST_BYTES
) {
    suspend fun load(sourceUrl: String): List<PlaylistEntry> = withContext(Dispatchers.IO) {
        val initial = validateHttpsUrl(sourceUrl)
        parse(download(initial))
    }

    fun parse(content: String): List<PlaylistEntry> {
        val entries = mutableListOf<PlaylistEntry>()
        var pendingTitle: String? = null
        var pendingGroup: String? = null
        var pendingLogo: String? = null
        var lineNumber = 0

        content.removePrefix("\uFEFF").lineSequence().forEach { raw ->
            lineNumber += 1
            val line = raw.trim()
            if (line.isEmpty()) return@forEach

            when {
                line.startsWith("#EXTINF", ignoreCase = true) -> {
                    val comma = line.indexOf(',')
                    val attributes = if (comma >= 0) line.substring(0, comma) else line
                    pendingTitle = if (comma >= 0) line.substring(comma + 1).trim().ifBlank { null } else null
                    pendingGroup = GROUP_ATTRIBUTE.find(attributes)?.groupValues?.get(1)
                    pendingLogo = LOGO_ATTRIBUTE.find(attributes)?.groupValues?.get(1)
                }
                line.startsWith("#EXTGRP:", ignoreCase = true) -> {
                    pendingGroup = line.substringAfter(':').trim().ifBlank { null }
                }
                line.startsWith("#") -> Unit
                else -> {
                    val streamUrl = runCatching { validateHttpsUrl(line) }.getOrNull()
                    if (streamUrl != null) {
                        val title = pendingTitle?.take(300)
                            ?: streamUrl.substringAfterLast('/').substringBefore('?').ifBlank { "Vídeo $lineNumber" }
                        val logo = pendingLogo?.let { runCatching { validateHttpsUrl(it) }.getOrNull() }
                        entries += PlaylistEntry(
                            id = "$lineNumber:$streamUrl",
                            title = title,
                            groupTitle = pendingGroup?.take(120),
                            logoUrl = logo,
                            streamUrl = streamUrl
                        )
                    }
                    pendingTitle = null
                    pendingGroup = null
                    pendingLogo = null
                }
            }
        }

        return entries.distinctBy { it.streamUrl }
    }

    private fun download(initialUrl: String): String {
        var current = initialUrl
        for (redirectCount in 0..MAX_REDIRECTS) {
            val connection = URL(current).openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = CONNECT_TIMEOUT_MS
                connection.readTimeout = READ_TIMEOUT_MS
                connection.instanceFollowRedirects = false
                connection.setRequestProperty("Accept", "audio/x-mpegurl, application/vnd.apple.mpegurl, text/plain, */*")
                connection.setRequestProperty("User-Agent", "CART3R/0.3")
                val status = connection.responseCode
                if (status in 300..399) {
                    val location = connection.getHeaderField("Location")
                        ?: throw IllegalStateException("O servidor redirecionou sem informar o destino.")
                    if (redirectCount == MAX_REDIRECTS) {
                        throw IllegalStateException("A playlist excedeu o limite de redirecionamentos.")
                    }
                    current = validateHttpsUrl(URI(current).resolve(location).toString())
                    continue
                }
                if (status !in 200..299) {
                    throw IllegalStateException("O servidor da playlist respondeu HTTP $status.")
                }

                val output = ByteArrayOutputStream()
                connection.inputStream.use { input ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        if (output.size() + count > maxBytes) {
                            throw IllegalStateException("A playlist ultrapassa o limite de ${maxBytes / 1024} KB.")
                        }
                        output.write(buffer, 0, count)
                    }
                }
                return output.toString(StandardCharsets.UTF_8.name())
            } finally {
                connection.disconnect()
            }
        }
        throw IllegalStateException("Não foi possível carregar a playlist.")
    }

    private fun validateHttpsUrl(value: String): String {
        val uri = runCatching { URI(value.trim()) }
            .getOrElse { throw IllegalArgumentException("URL inválida.") }
        require(uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()) {
            "Por segurança, a playlist e os vídeos precisam usar HTTPS."
        }
        return uri.toASCIIString()
    }

    companion object {
        private const val MAX_PLAYLIST_BYTES = 5 * 1024 * 1024
        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val READ_TIMEOUT_MS = 20_000
        private const val MAX_REDIRECTS = 4
        private val GROUP_ATTRIBUTE = Regex("""group-title="([^"]*)"""")
        private val LOGO_ATTRIBUTE = Regex("""tvg-logo="([^"]*)"""")
    }
}
