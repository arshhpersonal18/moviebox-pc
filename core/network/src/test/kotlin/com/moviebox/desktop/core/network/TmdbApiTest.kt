package com.moviebox.desktop.core.network

import com.moviebox.desktop.core.network.api.TmdbApi
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertIs

class TmdbApiTest {

    @Test
    fun `upcomingMovies filters out already released titles`() = runTest {
        val past = LocalDate.now().minusDays(5).toString()
        val future = LocalDate.now().plusDays(14).toString()

        val mockEngine = MockEngine {
            respond(
                content = """
                    {
                      "page": 1,
                      "total_pages": 1,
                      "results": [
                        { "id": 1, "title": "Already Out", "release_date": "$past", "vote_average": 7.2 },
                        { "id": 2, "title": "Future Film", "release_date": "$future", "vote_average": 8.1 }
                      ]
                    }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }
        val api = TmdbApi(
            client = HttpClientFactory.create(mockEngine),
            credentials = TmdbCredentialProvider { "test_key" }
        )

        val result = api.upcomingMovies()
        assertIs<NetworkResult.Success<*>>(result)
        val items = (result as NetworkResult.Success).data.items
        assertEquals(1, items.size)
        assertEquals("Future Film", items.first().title)
    }
}
