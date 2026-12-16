package com.cart3r.domain.usecase

import com.cart3r.domain.model.Media
import com.cart3r.domain.model.MediaType
import com.cart3r.domain.repository.MediaRepository

class SearchMedia(private val repository: MediaRepository) {
    suspend operator fun invoke(query: String, type: MediaType? = null): List<Media> {
        val normalized = query.trim()
        if (normalized.isEmpty()) return emptyList()
        return repository.search(normalized, type)
    }
}
