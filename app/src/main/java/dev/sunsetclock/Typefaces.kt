package dev.sunsetclock

import android.content.Context
import android.graphics.Typeface

object Typefaces {
    /** Roboto Light, the system font used by the other widget text. */
    fun robotoLight(): Typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)

    /** Roboto Regular, one notch heavier than Light (used for the thin clock). */
    fun robotoRegular(): Typeface = Typeface.create("sans-serif", Typeface.NORMAL)

    /** Azeret Mono (bundled variable font, plain zero) at the given weight; falls back to Roboto Regular. */
    fun azeret(context: Context, weight: Int): Typeface {
        return try {
            Typeface.Builder(context.assets, "fonts/AzeretMono.ttf")
                .setFontVariationSettings("'wght' $weight")
                .build() ?: robotoRegular()
        } catch (e: Exception) {
            robotoRegular()
        }
    }

    /** Outfit (bundled variable font) at the given weight; falls back to Roboto Light. */
    fun outfit(context: Context, weight: Int): Typeface {
        return try {
            Typeface.Builder(context.assets, "fonts/Outfit.ttf")
                .setFontVariationSettings("'wght' $weight")
                .build() ?: robotoLight()
        } catch (e: Exception) {
            robotoLight()
        }
    }
}
