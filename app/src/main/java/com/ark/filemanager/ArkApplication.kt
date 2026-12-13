package com.ark.filemanager

import android.app.Application

/**
 * Ark File Manager — Application class
 *
 * Privacy policy:
 *  - No analytics SDK initialized
 *  - No crash reporting SDK (use Android's built-in crash handler)
 *  - No advertising ID accessed
 *  - No remote config fetched
 *  - No background network calls, ever
 *
 * This is intentionally minimal.
 */
class ArkApplication : Application() {

    companion object {
        lateinit var instance: ArkApplication
            private set
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        val imageLoader = coil.ImageLoader.Builder(this)
            .components {
                add(coil.decode.VideoFrameDecoder.Factory())
            }
            .build()
        coil.Coil.setImageLoader(imageLoader)

        // ── Nothing to initialize. ──────────────────────────────────────────
        // Ark is intentionally free of third-party SDKs.
        // No Firebase. No Crashlytics. No Amplitude. No Mixpanel.
        // No background services started here.
        // ────────────────────────────────────────────────────────────────────
    }
}
