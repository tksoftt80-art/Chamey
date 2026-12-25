package app.chamey.android

import app.chamey.android.data.ApiFailure
import app.chamey.android.data.ChameyApi
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ChameyApiTest {
    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun loadsHealthAndConfigFromServer() {
        server.enqueue(
            MockResponse().setBody("""{"data":{"status":"ok"},"meta":{"requestId":"1"}}"""),
        )
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "data": {
                    "minAppVersion": "0.1.0",
                    "applicationId": "app.chamey.android",
                    "locales": { "enabled": ["en", "ro"], "fallback": "en" },
                    "featureFlags": {
                      "accounts": true,
                      "feed": false,
                      "upload": false,
                      "live": false,
                      "wallet": false,
                      "maintenance": false
                    },
                    "legal": { "termsVersion": "2026-12-01", "privacyVersion": "2026-12-01" }
                  },
                  "meta": { "requestId": "2" }
                }
                """.trimIndent(),
            ),
        )

        val api = ChameyApi(
            baseUrl = server.url("/v1/").toString(),
            localeTag = "ro",
            appVersion = "0.2.0",
        )
        val health = api.health()
        val config = api.config()
        assertEquals("ok", health.getJSONObject("data").getString("status"))
        assertEquals("app.chamey.android", config.applicationId)
        assertEquals("/v1/health", server.takeRequest().path)
        val configRequest = server.takeRequest()
        assertEquals("/v1/config", configRequest.path)
        assertEquals("ro", configRequest.getHeader("Accept-Language"))
    }

    @Test
    fun failsWhenApiUrlMissing() {
        val api = ChameyApi(baseUrl = "", localeTag = "en", appVersion = "0.1.0")
        try {
            api.health()
            throw AssertionError("Expected unconfigured failure")
        } catch (error: ApiFailure.Unconfigured) {
            assertTrue(true)
        }
    }
}
