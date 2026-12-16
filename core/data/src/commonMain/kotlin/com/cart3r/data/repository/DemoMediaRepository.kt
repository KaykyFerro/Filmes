package com.cart3r.data.repository

import com.cart3r.domain.model.Media
import com.cart3r.domain.model.MediaId
import com.cart3r.domain.model.MediaType
import com.cart3r.domain.repository.MediaRepository

/** Local seed data for UI development. Replace with authorized provider adapters. */
class DemoMediaRepository : MediaRepository {
    private val items = listOf(
        Media(MediaId("demo-movie-1"), "Catálogo de demonstração", MediaType.MOVIE,
            "Conteúdo fictício usado somente para validar a interface.", null, null, 2026, listOf("Demonstração")),
        Media(MediaId("demo-series-1"), "Série de demonstração", MediaType.SERIES,
            "Exemplo local. Nenhuma fonte externa foi conectada.", null, null, 2026, listOf("Demonstração"))
    )

    override suspend fun getFeatured(): List<Media> = items
    override suspend fun search(query: String, type: MediaType?): List<Media> =
        items.filter { (type == null || it.type == type) && it.title.contains(query, ignoreCase = true) }
    override suspend fun getById(id: MediaId): Media? = items.firstOrNull { it.id == id }
}
