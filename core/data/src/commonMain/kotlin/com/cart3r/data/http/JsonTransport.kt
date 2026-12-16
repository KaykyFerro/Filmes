package com.cart3r.data.http

import com.google.gson.JsonObject

fun interface JsonTransport {
    fun get(path: String): JsonObject
}

class ProviderHttpException(
    val statusCode: Int,
    message: String
) : RuntimeException(message)
