package app.chamey.android.media

object MediaLimits {
    const val IN_APP_MAX_DURATION_MS = 480_000L
    const val IMPORT_MAX_DURATION_MS = 3_600_000L
    const val IMPORT_MAX_BYTES = 8_589_934_592L
    const val PART_SIZE_BYTES = 8_388_608

    fun cameraViolation(durationMs: Long): String? =
        if (durationMs > IN_APP_MAX_DURATION_MS) "in_app_max_8_min" else null

    fun importViolation(durationMs: Long, byteSize: Long): String? = when {
        durationMs > IMPORT_MAX_DURATION_MS -> "import_max_1_hour"
        byteSize > IMPORT_MAX_BYTES -> "import_max_8_gb"
        durationMs <= 0L || byteSize <= 0L -> "invalid"
        else -> null
    }
}
