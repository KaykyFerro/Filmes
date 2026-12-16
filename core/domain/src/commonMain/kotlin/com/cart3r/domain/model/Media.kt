package com.cart3r.domain.model

enum class MediaType { MOVIE, SERIES }

data class MediaId(val value: String) {
    init { require(value.isNotBlank()) { "MediaId cannot be blank" } }
}

data class Media(
    val id: MediaId,
    val title: String,
    val type: MediaType,
    val synopsis: String,
    val posterUrl: String?,
    val backdropUrl: String?,
    val releaseYear: Int?,
    val genres: List<String>
) {
    init { require(title.isNotBlank()) { "Media title cannot be blank" } }
}
