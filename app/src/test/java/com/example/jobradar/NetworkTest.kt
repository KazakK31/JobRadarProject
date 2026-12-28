package com.example.jobradar

import com.example.jobradar.background.shouldRetry
import com.example.jobradar.data.network.HeadHunterSource
import com.example.jobradar.data.network.HimalayasSource
import com.example.jobradar.data.network.NetworkModule
import com.example.jobradar.data.network.toLoadError
import com.example.jobradar.model.LoadError
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Настоящий Retrofit, но вместо сайта маленький сервер внутри теста. */
class NetworkTest {
    private val server = MockWebServer()
    private val network = NetworkModule(hhToken = "secret", contact = "me@example.com")

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() = server.shutdown()

    private fun himalayas() = HimalayasSource(network.himalayasApi(server.url("/").toString()))
    private fun headHunter() = HeadHunterSource(network.headHunterApi(server.url("/").toString()))

    private fun errorOf(block: suspend () -> Unit): LoadError? = runBlocking {
        try {
            block()
            null
        } catch (e: Exception) {
            e.toLoadError()
        }
    }

    @Test
    fun `hh request has a token and pages start with zero`() = runBlocking {
        server.enqueue(MockResponse().setBody("""{"items":[],"pages":1}"""))
        val page = headHunter().search("kotlin", page = 1)

        val request = server.takeRequest()
        assertEquals("Bearer secret", request.getHeader("Authorization"))
        assertEquals("0", request.requestUrl!!.queryParameter("page"))
        assertEquals("kotlin", request.requestUrl!!.queryParameter("text"))
        assertNull(page.nextPage)
    }

    @Test
    fun `http codes become clear reasons`() {
        val expected = mapOf(
            403 to LoadError.NO_ACCESS,
            429 to LoadError.TOO_MANY_REQUESTS,
            500 to LoadError.SERVER,
        )
        expected.forEach { (code, error) ->
            server.enqueue(MockResponse().setResponseCode(code))
            assertEquals(error, errorOf { himalayas().search("kotlin", 1) })
        }
    }

    @Test
    fun `broken json does not crash the app`() {
        server.enqueue(MockResponse().setBody("<html>oops</html>"))
        assertEquals(LoadError.BAD_DATA, errorOf { himalayas().search("kotlin", 1) })
        server.enqueue(MockResponse().setBody("{}"))
        assertEquals(LoadError.BAD_DATA, errorOf { himalayas().search("kotlin", 1) })
    }

    @Test
    fun `worker retries only temporary errors`() {
        assertTrue(shouldRetry(LoadError.NO_INTERNET, attempt = 0))
        assertFalse(shouldRetry(LoadError.NO_INTERNET, attempt = 3))
        assertFalse(shouldRetry(LoadError.NO_ACCESS, attempt = 0))
    }
}
