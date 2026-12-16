package com.cart3r.data.repository

import com.cart3r.data.http.JsonTransport
import com.cart3r.data.http.ProviderHttpException
import com.cart3r.data.http.UrlConnectionJsonTransport
import com.cart3r.domain.model.CatalogKind
import com.cart3r.domain.model.Media
import com.cart3r.domain.model.MediaEpisode
import com.cart3r.domain.model.MediaId
import com.cart3r.domain.model.MediaType
import com.cart3r.domain.repository.MediaRepository
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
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

    private data class CacheEntry<T>(val expiresAt: Long, val value: T)

    private val catalogCache = ConcurrentHashMap<String, CacheEntry<List<Media>>>()
    private val metaCache = ConcurrentHashMap<String, CacheEntry<Media?>>()

    override suspend fun getFeatured(): List<Media> = withContext(Dispatchers.IO) {
        loadBothTypes { type -> fetchCatalog(type, CatalogKind.POPULAR, null, null, 0) }
    }

    override suspend fun getCatalog(
        type: MediaType,
        kind: CatalogKind,
        genreOrYear: String?,
        skip: Int
    ): List<Media> = withContext(Dispatchers.IO) {
        require(skip >= 0) { "skip cannot be negative" }
        val catalogType = type.apiType
        val extraValue = if (kind == CatalogKind.NEW_RELEASES) {
            genreOrYear ?: java.time.Year.now().value.toString()
        } else {
            genreOrYear
        }
        fetchCatalog(catalogType, kind, null, extraValue, skip)
    }

    override suspend fun search(query: String, type: MediaType?): List<Media> {
        val normalized = query.trim()
        if (normalized.isEmpty()) return emptyList()

        return withContext(Dispatchers.IO) {
            when (type) {
                MediaType.MOVIE -> fetchCatalog("movie", CatalogKind.POPULAR, normalized, null, 0)
                MediaType.SERIES -> fetchCatalog("series", CatalogKind.POPULAR, normalized, null, 0)
                null -> loadBothTypes { mediaType ->
                    fetchCatalog(mediaType, CatalogKind.POPULAR, normalized, null, 0)
                }
            }
        }
    }

    override suspend fun getById(id: MediaId): Media? = withContext(Dispatchers.IO) {
        if (!id.value.matches(Regex("^tt[0-9]+$"))) return@withContext null
        val safeId = encodePathSegment(id.value)
        val movie = fetchMeta("movie", safeId)
        movie ?: fetchMeta("series", safeId)
    }

    private fun loadBothTypes(fetch: (String) -> List<Media>): List<Media> {
        var movieItems: List<Media>? = null
        var seriesItems: List<Media>? = null
        var firstFailure: Throwable? = null

        try {
            movieItems = fetch("movie")
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            firstFailure = error
        }

        try {
            seriesItems = fetch("series")
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            if (firstFailure == null) firstFailure = error
        }

        if (movieItems == null && seriesItems == null) {
            throw firstFailure ?: IllegalStateException("Both catalog requests failed")
        }

        return (movieItems.orEmpty() + seriesItems.orEmpty()).distinctBy { it.id.value }
    }

    private fun fetchCatalog(
        type: String,
        kind: CatalogKind,
        query: String?,
        genreOrYear: String?,
        skip: Int
    ): List<Media> {
        val path = buildString {
            append("catalog/")
            append(type)
            append("/")
            append(kind.providerCatalogId)
            if (!query.isNullOrBlank()) {
                append("/search=")
                append(encodePathSegment(query))
            }
            if (!genreOrYear.isNullOrBlank()) {
                append("/genre=")
                append(encodePathSegment(genreOrYear))
            }
            if (skip > 0) {
                append("/skip=")
                append(skip)
            }
            append(".json")
        }

        catalogCache[path]?.let { cached ->
            if (System.currentTimeMillis() < cached.expiresAt) return cached.value
        }

        val root = transport.get(path)
        val metas = root.getAsJsonArray("metas") ?: return emptyList()
        val result = metas.mapNotNull { element ->
            if (!element.isJsonObject) null else element.asJsonObject.toMedia(type)
        }
        if (catalogCache.size > MAX_CACHED_CATALOGS) catalogCache.clear()
        catalogCache[path] = CacheEntry(System.currentTimeMillis() + CATALOG_CACHE_MS, result)
        return result
    }

    private fun fetchMeta(type: String, encodedId: String): Media? {
        val path = "meta/$type/$encodedId.json"
        metaCache[path]?.let { cached ->
            if (System.currentTimeMillis() < cached.expiresAt) return cached.value
        }

        val result = try {
            val root = transport.get(path)
            val meta = root.getAsJsonObject("meta")
            meta?.toMedia(type)
        } catch (error: ProviderHttpException) {
            if (error.statusCode == 404 || error.statusCode == 400) null else throw error
        }

        if (metaCache.size > MAX_CACHED_DETAILS) metaCache.clear()
        metaCache[path] = CacheEntry(System.currentTimeMillis() + DETAIL_CACHE_MS, result)
        return result
    }

    private val MediaType.apiType: String
        get() = when (this) {
            MediaType.MOVIE -> "movie"
            MediaType.SERIES -> "series"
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

        val episodes = get("videos")
            ?.takeIf { it.isJsonArray }
            ?.asJsonArray
            ?.mapNotNull { element ->
                if (!element.isJsonObject) return@mapNotNull null
                val video = element.asJsonObject
                val episodeId = video.stringValue("id") ?: return@mapNotNull null
                val episodeTitle = video.stringValue("title")
                    ?: video.stringValue("name")
                    ?: return@mapNotNull null
                MediaEpisode(
                    id = episodeId,
                    title = episodeTitle,
                    season = video.intValue("season"),
                    number = video.intValue("episode") ?: video.intValue("number"),
                    released = video.stringValue("released"),
                    synopsis = video.stringValue("overview") ?: video.stringValue("description"),
                    thumbnailUrl = video.stringValue("thumbnail")
                )
            }
            .orEmpty()

        return Media(
            id = MediaId(id),
            title = title,
            type = mediaType,
            synopsis = stringValue("description").orEmpty(),
            posterUrl = stringValue("poster"),
            backdropUrl = stringValue("background"),
            releaseYear = year,
            genres = genres,
            rating = stringValue("imdbRating")?.toDoubleOrNull(),
            directors = stringList("director"),
            cast = stringList("cast"),
            runtime = stringValue("runtime"),
            country = stringValue("country"),
            episodes = episodes
        )
    }

    private fun JsonObject.stringValue(name: String): String? {
        val value: JsonElement = get(name) ?: return null
        return if (value.isJsonNull || !value.isJsonPrimitive) null else value.asString
    }

    private fun JsonObject.stringList(name: String): List<String> =
        get(name)
            ?.takeIf { it.isJsonArray }
            ?.asJsonArray
            ?.mapNotNull { element ->
                if (element.isJsonPrimitive && !element.isJsonNull) element.asString else null
            }
            .orEmpty()

    private fun JsonObject.intValue(name: String): Int? {
        val value = get(name) ?: return null
        if (value.isJsonNull || !value.isJsonPrimitive) return null
        return runCatching { value.asInt }.getOrNull()
    }

    private fun encodePathSegment(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20")

    companion object {
        const val BASE_URL = "https://v3-cinemeta.strem.io"
        private const val CATALOG_CACHE_MS = 2 * 60 * 1000L
        private const val DETAIL_CACHE_MS = 20 * 60 * 1000L
        private const val MAX_CACHED_CATALOGS = 128
        private const val MAX_CACHED_DETAILS = 512
    }
}
