package com.cart3r.data

import com.cart3r.data.repository.DemoMediaRepository
import com.cart3r.domain.model.MediaType
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DemoMediaRepositoryTest {
    private val repository = DemoMediaRepository()

    @Test
    fun featuredContainsMovieAndSeries() = runBlocking {
        val featured = repository.getFeatured()
        assertTrue(featured.any { it.type == MediaType.MOVIE })
        assertTrue(featured.any { it.type == MediaType.SERIES })
    }

    @Test
    fun searchFiltersByMediaType() = runBlocking {
        val results = repository.search("demonstração", MediaType.MOVIE)
        assertEquals(1, results.size)
        assertEquals(MediaType.MOVIE, results.first().type)
    }
}
