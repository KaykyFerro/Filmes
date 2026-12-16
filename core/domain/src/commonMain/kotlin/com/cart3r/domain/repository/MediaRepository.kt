package com.cart3r.domain.repository

import com.cart3r.domain.model.Media
import com.cart3r.domain.model.MediaId
import com.cart3r.domain.model.MediaType

interface MediaRepository {
    suspend fun getFeatured(): List<Media>
    suspend fun search(query: String, type: MediaType? = null): List<Media>
    suspend fun getById(id: MediaId): Media?
}
