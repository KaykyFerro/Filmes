package com.cart3r.domain.model

data class MediaEpisode(
    val id: String,
    val title: String,
    val season: Int?,
    val number: Int?,
    val released: String?,
    val synopsis: String?,
    val thumbnailUrl: String?
) {
    init {
        require(id.isNotBlank()) { "Episode id cannot be blank" }
        require(title.isNotBlank()) { "Episode title cannot be blank" }
    }
}
