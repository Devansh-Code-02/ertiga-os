package com.ertigaos.headunit.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executors

data class BundledWallpaper(
    val id: String,
    val title: String,
    val subtitle: String,
    val isDark: Boolean,
    val previewHex: Int
) {
    val assetPath: String get() = "wallpapers/$id.png"
}

/**
 * 10 ultra-crisp 1920x1080 offline Apple CarPlay-style mesh/silk/metal/carbon wallpapers
 * bundled inside assets/wallpapers/ — zero fake car images, instant offline load.
 */
object WallpaperCatalog {
    val items: List<BundledWallpaper> = listOf(
        BundledWallpaper("liquid_glass_dark", "Liquid Glass Dark", "Midnight smoked glass ribbon", true, 0xFF1F273A.toInt()),
        BundledWallpaper("liquid_glass_light", "Liquid Glass Light", "Vibrant crimson-sky ribbon", false, 0xFFFF375F.toInt()),
        BundledWallpaper("carplay_obsidian", "CarPlay Obsidian", "iOS-style silk blue wave", true, 0xFF0A84FF.toInt()),
        BundledWallpaper("carplay_pearl", "CarPlay Pearl", "Bright daylight frost ribbon", false, 0xFFDBEAFE.toInt()),
        BundledWallpaper("carplay_aurora", "Luxury Aurora", "Sapphire & emerald night glow", true, 0xFF0284C7.toInt()),
        BundledWallpaper("carplay_sunset", "Highway Sunset", "Low-glare warm amber", true, 0xFFD97706.toInt()),
        BundledWallpaper("ertiga_auburn_red", "Auburn Red Silk", "Brushed metallic Ertiga red", true, 0xFF7D1F28.toInt()),
        BundledWallpaper("ertiga_oxford_blue", "Oxford Blue Silk", "Brushed metallic Ertiga blue", true, 0xFF1B3A6B.toInt()),
        BundledWallpaper("ertiga_magma_grey", "Magma Grey Titanium", "Brushed gunmetal finish", true, 0xFF4F555E.toInt()),
        BundledWallpaper("ertiga_dignity_brown", "Dignity Brown Bronze", "Warm metallic luxury", true, 0xFF5A4035.toInt()),
        BundledWallpaper("ertiga_arctic_white", "Arctic White Ceramic", "Clean pearl silver finish", false, 0xFFE2E8F0.toInt()),
        BundledWallpaper("ertiga_carbon_black", "Carbon Midnight", "Fine woven carbon fibre", true, 0xFF151922.toInt())
    )

    private val exec = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    fun find(id: String?): BundledWallpaper? = items.firstOrNull { it.id == id }

    fun loadAsync(ctx: Context, wp: BundledWallpaper, maxWidth: Int = 1280, onReady: (Bitmap?) -> Unit) {
        exec.execute {
            val bmp = try {
                val b = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                ctx.assets.open(wp.assetPath).use { BitmapFactory.decodeStream(it, null, b) }
                var sample = 1
                while (b.outWidth / (sample * 2) >= maxWidth) sample *= 2
                val o = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                ctx.assets.open(wp.assetPath).use { BitmapFactory.decodeStream(it, null, o) }
            } catch (_: Throwable) {
                null
            }
            main.post { onReady(bmp) }
        }
    }
}
