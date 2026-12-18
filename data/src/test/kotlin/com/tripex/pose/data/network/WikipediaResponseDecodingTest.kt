package com.tripex.pose.data.network

import com.tripex.pose.data.repository.NearbyRepositoryImpl
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WikipediaResponseDecodingTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    /** Trimmed from a real `generator=geosearch` answer. */
    @Test
    fun `an answer decodes into places with a position, a picture and a description`() {
        val body = """
            {"batchcomplete":"","query":{"pages":{
              "1":{"pageid":1,"ns":0,"title":"Wawel","index":1,
                   "coordinates":[{"lat":50.054,"lon":19.935,"primary":"","globe":"earth"}],
                   "thumbnail":{"source":"https://upload.example/wawel.jpg","width":200,"height":150},
                   "description":"zamek w Krakowie"},
              "2":{"pageid":2,"ns":0,"title":"No position","index":2},
              "3":{"pageid":3,"ns":0,"title":"Bare","index":3,
                   "coordinates":[{"lat":50.1,"lon":19.9,"primary":"","globe":"earth"}]}
            }}}
        """.trimIndent()

        val places = NearbyRepositoryImpl.decode(json.decodeFromString<WikipediaResponseDto>(body))

        assertEquals(setOf("Wawel", "Bare"), places.map { it.title }.toSet())
        val wawel = places.single { it.title == "Wawel" }
        assertEquals(50.054, wawel.latitude, 1e-9)
        assertEquals(19.935, wawel.longitude, 1e-9)
        assertEquals("zamek w Krakowie", wawel.description)
        assertEquals("https://upload.example/wawel.jpg", wawel.thumbnailUrl)
        assertNull(places.single { it.title == "Bare" }.thumbnailUrl)
    }

    @Test
    fun `an answer with no results has no query at all and decodes to nothing`() {
        val body = """{"batchcomplete":""}"""

        assertEquals(emptyList<Any>(), NearbyRepositoryImpl.decode(json.decodeFromString<WikipediaResponseDto>(body)))
    }
}
