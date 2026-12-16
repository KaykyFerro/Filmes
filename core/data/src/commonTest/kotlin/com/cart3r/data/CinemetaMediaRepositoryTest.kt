package com.cart3r.data

import com.cart3r.data.http.JsonTransport
import com.cart3r.data.http.ProviderHttpException
import com.cart3r.data.repository.CinemetaMediaRepository
import com.cart3r.domain.model.CatalogKind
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


    @Test
    fun catalogSupportsGenreAndPagination() = runBlocking {
        val route = "catalog/movie/imdbRating/genre=Drama/skip=20.json"
        val transport = FakeTransport(
            route to json("""{"metas":[{"id":"tt020","type":"movie","name":"Drama A"}]}""")
        )

        val results = CinemetaMediaRepository(transport).getCatalog(
            type = MediaType.MOVIE,
            kind = CatalogKind.TOP_RATED,
            genreOrYear = "Drama",
            skip = 20
        )

        assertEquals(route, transport.paths.single())
        assertEquals("Drama A", results.single().title)
    }

    @Test
    fun newReleasesUsesYearCatalog() = runBlocking {
        val route = "catalog/series/year/genre=2026.json"
        val transport = FakeTransport(
            route to json("""{"metas":[{"id":"tt026","type":"series","name":"Série 2026","releaseInfo":"2026"}]}""")
        )

        val results = CinemetaMediaRepository(transport).getCatalog(
            type = MediaType.SERIES,
            kind = CatalogKind.NEW_RELEASES,
            genreOrYear = "2026"
        )

        assertEquals(route, transport.paths.single())
        assertEquals(2026, results.single().releaseYear)
    }

    @Test
    fun rejectsNegativeSkip() = runBlocking {
        val transport = FakeTransport()
        kotlin.test.assertFailsWith<IllegalArgumentException> {
            runBlocking {
                CinemetaMediaRepository(transport).getCatalog(
                    type = MediaType.MOVIE,
                    kind = CatalogKind.POPULAR,
                    skip = -1
                )
            }
        }
        assertTrue(transport.paths.isEmpty())
    }

    @Test
    fun cachesCatalogResponse() = runBlocking {
        val route = "catalog/movie/top.json"
        val transport = FakeTransport(
            route to json("""{"metas":[{"id":"tt050","type":"movie","name":"Cached"}]}""")
        )
        val repository = CinemetaMediaRepository(transport)

        repository.getCatalog(MediaType.MOVIE)
        repository.getCatalog(MediaType.MOVIE)

        assertEquals(1, transport.paths.size)
    }


    @Test
    fun metadataMapsCreditsRatingAndEpisodes() = runBlocking {
        val transport = FakeTransport(
            "meta/series/tt909.json" to json(
                """{"meta":{"id":"tt909","type":"series","name":"Série completa","imdbRating":"8.7","director":["Diretor A"],"cast":["Ator A","Atriz B"],"runtime":"45 min","country":"BR","videos":[{"id":"tt909:1:1","title":"Episódio 1","season":1,"episode":1,"released":"2024-01-01","overview":"Resumo do episódio","thumbnail":"https://img/ep.jpg"}]}}"""
            )
        )

        val result = CinemetaMediaRepository(transport).getById(MediaId("tt909"))

        assertEquals(8.7, result?.rating)
        assertEquals(listOf("Diretor A"), result?.directors)
        assertEquals(listOf("Ator A", "Atriz B"), result?.cast)
        assertEquals("45 min", result?.runtime)
        assertEquals("BR", result?.country)
        assertEquals(1, result?.episodes?.size)
        assertEquals("Episódio 1", result?.episodes?.single()?.title)
        assertEquals(1, result?.episodes?.single()?.season)
        assertEquals("Resumo do episódio", result?.episodes?.single()?.synopsis)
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
