package com.cart3r.domain.model

enum class CatalogKind(val providerCatalogId: String) {
    POPULAR("top"),
    NEW_RELEASES("year"),
    TOP_RATED("imdbRating")
}
