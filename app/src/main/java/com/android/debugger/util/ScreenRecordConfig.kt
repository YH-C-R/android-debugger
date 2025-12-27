package com.android.debugger.util

/**
 * Configuration class for screen recording settings.
 * Makes it easy to:
 * - Change settings without modifying code
 * - Support different quality profiles
 * - Test with different configurations
 */
data class ScreenRecordConfig(
    val videoFrameRate: Int = DEFAULT_FRAME_RATE,
    val videoBitRate: Int = DEFAULT_BIT_RATE,
    val outputDirectory: String = DEFAULT_OUTPUT_DIR,
    val fileNamePrefix: String = DEFAULT_FILE_PREFIX
) {
    companion object {
        const val DEFAULT_FRAME_RATE = 30
        const val DEFAULT_BIT_RATE = 5 * 1024 * 1024 // 5 Mbps
        const val DEFAULT_OUTPUT_DIR = "video_record"
        const val DEFAULT_FILE_PREFIX = "screen_record_"

        // Quality profiles for easy extension
        val QUALITY_LOW = ScreenRecordConfig(
            videoFrameRate = 15,
            videoBitRate = 2 * 1024 * 1024
        )

        val QUALITY_MEDIUM = ScreenRecordConfig(
            videoFrameRate = 30,
            videoBitRate = 5 * 1024 * 1024
        )

        val QUALITY_HIGH = ScreenRecordConfig(
            videoFrameRate = 60,
            videoBitRate = 10 * 1024 * 1024
        )
    }
}