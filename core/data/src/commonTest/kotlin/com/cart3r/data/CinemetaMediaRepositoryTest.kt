package com.cart3r.data

import com.cart3r.data.http.JsonTransport
import com.cart3r.data.http.ProviderHttpException
import com.cart3r.data.repository.CinemetaMediaRepository
import com.cart3r.domain.model.MediaId
import com.cart3r.domain.model.MediaType
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CinemetaMediaRepositoryTest {

    @Test
    fun featuredMapsMoviesAndSeries() = runBlocking {
        val transport = FakeTransport(
            "catalog/movie/top.json" to json("""{"metas":[{"id":"tt001","type":"movie","name":"Filme A","description":"Sinopse","poster":"https://img/a.jpg","releaseInfo":"2024","genres":["Drama"]}]}"""),
            "catalog/series/top.json" to json("""{"metas":[{"id":"tt002","type":"series","name":"Série B","description":"Resumo","releaseInfo":"2023"}]}""")
        )

        val results = CinemetaMediaRepository(transport).getFeatured()

        assertEquals(2, results.size)
        assertEquals(MediaType.MOVIE, results.first { it.id.value == "tt001" }.type)
        assertEquals(2024, results.first { it.id.value == "tt001" }.releaseYear)
        assertEquals(listOf("Drama"), results.first { it.id.value == "tt001" }.genres)
        assertEquals(MediaType.SERIES, results.first { it.id.value == "tt002" }.type)
    }

    @Test
    fun searchEncodesQueryAndFiltersByType() = runBlocking {
        val transport = FakeTransport(
            "catalog/series/top/search=The%20Office.json" to json("""{"metas":[{"id":"tt010","type":"series","name":"The Office"}]}""")
        )

        val results = CinemetaMediaRepository(transport).search("The Office", MediaType.SERIES)

        assertEquals("catalog/series/top/search=The%20Office.json", transport.paths.single())
        assertEquals("The Office", results.single().title)
    }

    @Test
    fun blankSearchDoesNotCallProvider() = runBlocking {
        val transport = FakeTransport()
        assertTrue(CinemetaMediaRepository(transport).search("   ").isEmpty())
        assertTrue(transport.paths.isEmpty())
    }

    @Test
    fun getByIdFallsBackFromMovieToSeries() = runBlocking {
        val transport = FakeTransport(
            "meta/movie/tt123.json" to ProviderHttpException(404, "not found"),
            "meta/series/tt123.json" to json("""{"meta":{"id":"tt123","type":"series","name":"Série encontrada"}}""")
        )

        val result = CinemetaMediaRepository(transport).getById(MediaId("tt123"))

        assertEquals("Série encontrada", result?.title)
        assertEquals(MediaType.SERIES, result?.type)
    }

    @Test
    fun missingMetaReturnsNull() = runBlocking {
        val transport = FakeTransport(
            "meta/movie/tt404.json" to ProviderHttpException(404, "not found"),
            "meta/series/tt404.json" to ProviderHttpException(404, "not found")
        )
        assertNull(CinemetaMediaRepository(transport).getById(MediaId("tt404")))
    }

    private class FakeTransport(
        private vararg val responses: Pair<String, Any>
    ) : JsonTransport {
        val paths = mutableListOf<String>()
        override fun get(path: String): JsonObject {
            paths += path
            val response = responses.firstOrNull { it.first == path }?.second
                ?: throw ProviderHttpException(404, "Missing fixture")
            if (response is Throwable) throw response
            return response as JsonObject
        }
    }

    private fun json(text: String): JsonObject = JsonParser.parseString(text).asJsonObject
}
