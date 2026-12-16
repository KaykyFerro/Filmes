package com.cart3r.data.repository

import com.cart3r.data.http.JsonTransport
import com.cart3r.data.http.ProviderHttpException
import com.cart3r.data.http.UrlConnectionJsonTransport
import com.cart3r.domain.model.Media
import com.cart3r.domain.model.MediaId
import com.cart3r.domain.model.MediaType
import com.cart3r.domain.repository.MediaRepository
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Public metadata catalog adapter for Cinemeta.
 *
 * Cinemeta exposes catalog and metadata resources, not playback streams.
 * This adapter intentionally never resolves or fabricates video URLs.
 */
class CinemetaMediaRepository(
    private val transport: JsonTransport = UrlConnectionJsonTransport(BASE_URL)
) : MediaRepository {

    override suspend fun getFeatured(): List<Media> = withContext(Dispatchers.IO) {
        loadBothTypes { type -> fetchCatalog(type, null) }
    }

    override suspend fun search(query: String, type: MediaType?): List<Media> {
        val normalized = query.trim()
        if (normalized.isEmpty()) return emptyList()

        return withContext(Dispatchers.IO) {
            when (type) {
                MediaType.MOVIE -> fetchCatalog("movie", normalized)
                MediaType.SERIES -> fetchCatalog("series", normalized)
                null -> loadBothTypes { mediaType -> fetchCatalog(mediaType, normalized) }
            }
        }
    }

    override suspend fun getById(id: MediaId): Media? = withContext(Dispatchers.IO) {
        val safeId = encodePathSegment(id.value)
        val movie = fetchMeta("movie", safeId)
        movie ?: fetchMeta("series", safeId)
    }

    private fun loadBothTypes(fetch: (String) -> List<Media>): List<Media> {
        val movieResult = runCatching { fetch("movie") }
        val seriesResult = runCatching { fetch("series") }
        if (movieResult.isFailure && seriesResult.isFailure) {
            throw movieResult.exceptionOrNull() ?: seriesResult.exceptionOrNull()!!
        }
        return (movieResult.getOrDefault(emptyList()) + seriesResult.getOrDefault(emptyList()))
            .distinctBy { it.id.value }
    }

    private fun fetchCatalog(type: String, query: String?): List<Media> {
        val path = buildString {
            append("catalog/")
            append(type)
            append("/top")
            if (!query.isNullOrBlank()) {
                append("/search=")
                append(encodePathSegment(query))
            }
            append(".json")
        }

        val root = transport.get(path)
        val metas = root.getAsJsonArray("metas") ?: return emptyList()
        return metas.mapNotNull { element ->
            if (!element.isJsonObject) null else element.asJsonObject.toMedia(type)
        }
    }

    private fun fetchMeta(type: String, encodedId: String): Media? {
        return try {
            val root = transport.get("meta/$type/$encodedId.json")
            val meta = root.getAsJsonObject("meta") ?: return null
            meta.toMedia(type)
        } catch (error: ProviderHttpException) {
            if (error.statusCode == 404 || error.statusCode == 400) null else throw error
        }
    }

    private fun JsonObject.toMedia(fallbackType: String): Media? {
        val id = stringValue("id") ?: return null
        val title = stringValue("name") ?: return null
        val providerType = stringValue("type") ?: fallbackType
        val mediaType = when (providerType.lowercase()) {
            "movie" -> MediaType.MOVIE
            "series" -> MediaType.SERIES
            else -> return null
        }

        val releaseInfo = stringValue("releaseInfo")
        val year = releaseInfo
            ?.take(4)
            ?.toIntOrNull()
            ?: stringValue("released")?.take(4)?.toIntOrNull()

        val genres = get("genres")
            ?.takeIf { it.isJsonArray }
            ?.asJsonArray
            ?.mapNotNull { if (it.isJsonPrimitive) it.asString else null }
            .orEmpty()

        return Media(
            id = MediaId(id),
            title = title,
            type = mediaType,
            synopsis = stringValue("description").orEmpty(),
            posterUrl = stringValue("poster"),
            backdropUrl = stringValue("background"),
            releaseYear = year,
            genres = genres
        )
    }

    private fun JsonObject.stringValue(name: String): String? {
        val value: JsonElement = get(name) ?: return null
        return if (value.isJsonNull || !value.isJsonPrimitive) null else value.asString
    }

    private fun encodePathSegment(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20")

    companion object {
        const val BASE_URL = "https://v3-cinemeta.strem.io"
    }
}
