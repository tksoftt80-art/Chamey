package app.chamey.android

import app.chamey.android.data.ApiFailure
import app.chamey.android.data.ChameyApi
import app.chamey.android.data.compareSemver
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteConfigParseTest {
    @Test
    fun parsesStage1Config() {
        val data = JSONObject(
            """
            {
              "minAppVersion": "0.1.0",
              "applicationId": "app.chamey.android",
              "locales": { "enabled": ["en", "ro"], "fallback": "en" },
              "featureFlags": {
                "accounts": false,
                "feed": false,
                "upload": false,
                "live": false,
                "wallet": false,
                "maintenance": false
              }
            }
            """.trimIndent(),
        )
        val config = ChameyApi.parseConfig(data)
        assertEquals("0.1.0", config.minAppVersion)
        assertEquals(listOf("en", "ro"), config.locales)
        assertFalse(config.accountsEnabled)
        assertFalse(config.feedEnabled)
        assertFalse(config.uploadEnabled)
        assertFalse(config.maintenance)
    }

    @Test(expected = ApiFailure.InvalidPayload::class)
    fun rejectsUnexpectedApplicationId() {
        val data = JSONObject(
            """
            {
              "minAppVersion": "0.1.0",
              "applicationId": "com.other.app",
              "locales": { "enabled": ["en"], "fallback": "en" },
              "featureFlags": { "accounts": false, "feed": false, "maintenance": false }
            }
            """.trimIndent(),
        )
        ChameyApi.parseConfig(data)
    }

    @Test
    fun comparesSemver() {
        assertTrue(compareSemver("0.1.0", "0.1.0") == 0)
        assertTrue(compareSemver("0.1.0", "0.2.0") < 0)
        assertTrue(compareSemver("1.0.0", "0.9.9") > 0)
    }
}
