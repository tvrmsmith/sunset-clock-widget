package dev.sunsetclock

import android.content.Context
import android.graphics.Typeface

object Typefaces {
    /** Roboto Light, the system font used by the other widget text. */
    fun robotoLight(): Typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)

    /** Roboto Regular, one notch heavier than Light (used for the thin clock). */
    fun robotoRegular(): Typeface = Typeface.create("sans-serif", Typeface.NORMAL)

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
