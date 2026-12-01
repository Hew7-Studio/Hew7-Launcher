package dev.hew7.launcher

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.memory.MemoryCache
import dev.hew7.launcher.ui.Backdrops
import dev.hew7.launcher.ui.MiniSprites

/**
 * Keeps Hew7 light while another app is in front. TVs have about 2 GB: pictures Hew7 isn't showing
 * shouldn't push the app you're watching into swap.
 */
class Hew7App : Application(), SingletonImageLoader.Factory {

    // Room for the wallpaper on screen, the next one and a crossfade, plus artwork. Coil's default
    // is a share of the app's allowance and grew past 60 MB on a TV as wallpapers cycled.
    override fun newImageLoader(context: PlatformContext) = ImageLoader.Builder(context)
        .memoryCache { MemoryCache.Builder().maxSizeBytes(32L * 1024 * 1024).build() }
        .build()

    /**
     * Called when the home screen goes behind an app. What's on screen stays held by the screen
     * itself; cached copies and festive sprites reload from disk when they're needed again.
     * Not left to onTrimMemory: Hew7 Helper (an accessibility service) keeps the process important,
     * so Android never sends it the "hidden" signal.
     */
    fun releaseCaches() {
        SingletonImageLoader.get(this).memoryCache?.clear()
        MiniSprites.clear()
        Backdrops.clear()
    }
}
