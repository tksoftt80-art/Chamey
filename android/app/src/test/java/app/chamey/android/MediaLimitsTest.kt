package app.chamey.android

import app.chamey.android.media.MediaLimits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaLimitsTest {
    @Test
    fun rejectsCameraOverEightMinutes() {
        assertEquals("in_app_max_8_min", MediaLimits.cameraViolation(480_001))
        assertNull(MediaLimits.cameraViolation(480_000))
    }

    @Test
    fun rejectsImportOverHourOrEightGb() {
        assertEquals("import_max_1_hour", MediaLimits.importViolation(3_600_001, 1_000))
        assertEquals("import_max_8_gb", MediaLimits.importViolation(10_000, 8_589_934_593))
        assertNull(MediaLimits.importViolation(10_000, 2_000_000))
    }
}
