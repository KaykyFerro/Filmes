package com.cart3r.data.http

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

class UrlConnectionJsonTransport(
    private val baseUrl: String,
    private val userAgent: String = "CART3R/0.2 (Android; Desktop)",
    private val connectTimeoutMs: Int = 10_000,
    private val readTimeoutMs: Int = 15_000,
    private val maxResponseBytes: Int = 5 * 1024 * 1024
) : JsonTransport {

    init {
        require(baseUrl.startsWith("https://")) {
            "Catalog providers must use HTTPS"
        }
    }

    override fun get(path: String): JsonObject {
        require(path.isNotBlank() && !path.startsWith("//")) { "Invalid provider path" }
        val normalizedPath = path.removePrefix("/")
        val connection = (URL("${baseUrl.trimEnd('/')}/$normalizedPath").openConnection()
            as HttpURLConnection)

        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = connectTimeoutMs
            connection.readTimeout = readTimeoutMs
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("User-Agent", userAgent)

            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.use { readLimited(it) }.orEmpty()

            if (status !in 200..299) {
                throw ProviderHttpException(status, "Catalog provider returned HTTP $status")
            }
            if (body.isBlank()) {
                throw IllegalStateException("Catalog provider returned an empty response")
            }

            return JsonParser.parseString(body).asJsonObject
        } finally {
            connection.disconnect()
        }
    }

    private fun readLimited(input: java.io.InputStream): String {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            require(total <= maxResponseBytes) { "Catalog response exceeded size limit" }
            output.write(buffer, 0, count)
        }
        return output.toString(Charsets.UTF_8.name())
    }
}
