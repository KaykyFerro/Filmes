package com.cart3r.domain

import com.cart3r.domain.model.MediaId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class MediaIdTest {
    @Test fun acceptsNonBlankId() {
        assertEquals("movie-1", MediaId("movie-1").value)
    }

    @Test fun rejectsBlankId() {
        assertFailsWith<IllegalArgumentException> { MediaId(" ") }
    }
}
