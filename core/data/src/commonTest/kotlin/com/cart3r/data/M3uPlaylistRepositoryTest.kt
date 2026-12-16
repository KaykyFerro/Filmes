package com.cart3r.data

import com.cart3r.data.playlist.M3uPlaylistRepository
import kotlin.test.Test
import kotlin.test.assertEquals

class M3uPlaylistRepositoryTest {
    private val repository = M3uPlaylistRepository()

    @Test
    fun parsesExtendedInfoAndSecureStreamUrls() {
        val playlist = """
            #EXTM3U
            #EXTINF:-1 tvg-logo="https://cdn.example/poster.jpg" group-title="Filmes",Filme de teste
            https://cdn.example/video/master.m3u8
            #EXTINF:-1 group-title="Séries",Episódio piloto
            https://cdn.example/episode.mp4
        """.trimIndent()

        val entries = repository.parse(playlist)

        assertEquals(2, entries.size)
        assertEquals("Filme de teste", entries[0].title)
        assertEquals("Filmes", entries[0].groupTitle)
        assertEquals("https://cdn.example/poster.jpg", entries[0].logoUrl)
        assertEquals("https://cdn.example/video/master.m3u8", entries[0].streamUrl)
        assertEquals("Séries", entries[1].groupTitle)
    }

    @Test
    fun skipsInsecureAndDuplicateStreams() {
        val playlist = """
            #EXTM3U
            #EXTINF:-1,Link inseguro
            http://example.com/movie.mp4
            #EXTINF:-1,Link seguro
            https://example.com/movie.mp4
            #EXTINF:-1,Duplicado
            https://example.com/movie.mp4
        """.trimIndent()

        val entries = repository.parse(playlist)

        assertEquals(1, entries.size)
        assertEquals("Link seguro", entries.single().title)
    }
}
