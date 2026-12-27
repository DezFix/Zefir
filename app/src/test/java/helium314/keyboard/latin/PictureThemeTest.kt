// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin

import androidx.core.graphics.ColorUtils
import helium314.keyboard.ShadowInputMethodManager2
import helium314.keyboard.keyboard.KeyboardTheme
import helium314.keyboard.keyboard.PhotoTheme
import helium314.keyboard.keyboard.PictureTheme
import helium314.keyboard.latin.common.ColorType
import helium314.keyboard.latin.utils.prefs
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(shadows = [ShadowInputMethodManager2::class])
class PictureThemeTest {
    /** 3:1 is the limit of WCAG for large text, letters on keys are large. */
    @Test fun lettersCanBeReadOnPictures() {
        for (theme in PictureTheme.gradients + PictureTheme.scenes) for (color in theme.colors) {
            val key = ColorUtils.compositeColors(theme.keyColor, color)
            assertTrue(ColorUtils.calculateContrast(theme.textColor, color) >= 3, "${theme.name}: ${Integer.toHexString(color)}")
            assertTrue(ColorUtils.calculateContrast(theme.textColor, key) >= 3, "${theme.name}: key on ${Integer.toHexString(color)}")
        }
    }

    @Test fun lettersCanBeReadOnColors() {
        val context = Robolectric.setupService(LatinIME::class.java)
        val themes = KeyboardTheme.getAvailableDefaultColors(context.prefs(), false).filter { it.startsWith("soft_") || it.startsWith("deep_") }
        assertEquals(12, themes.size)
        for (theme in themes) {
            val colors = KeyboardTheme.getColorsOfTheme(theme, context, false, true)
            for (background in listOf(ColorType.MAIN_BACKGROUND, ColorType.KEY_BACKGROUND, ColorType.FUNCTIONAL_KEY_BACKGROUND))
                assertTrue(ColorUtils.calculateContrast(colors.get(ColorType.KEY_TEXT), colors.get(background)) >= 4.5, "$theme: $background")
            assertTrue(ColorUtils.calculateContrast(android.graphics.Color.WHITE, colors.get(ColorType.ACTION_KEY_BACKGROUND)) >= 2.5, "$theme: action key")
        }
    }

    @Test fun graffitThemeHasReadableColors() {
        val context = Robolectric.setupService(LatinIME::class.java)
        for (isNight in listOf(false, true)) {
            val colors = KeyboardTheme.getColorsOfTheme(KeyboardTheme.THEME_GRAFFIT, context, isNight, true)
            val text = colors.get(ColorType.KEY_TEXT)
            for (background in listOf(ColorType.MAIN_BACKGROUND, ColorType.KEY_BACKGROUND, ColorType.FUNCTIONAL_KEY_BACKGROUND))
                assertTrue(ColorUtils.calculateContrast(text, colors.get(background)) >= 4.5, "graffit night=$isNight: $background")
            assertTrue(ColorUtils.calculateContrast(colors.get(ColorType.FUNCTIONAL_KEY_TEXT),
                colors.get(ColorType.FUNCTIONAL_KEY_BACKGROUND)) >= 4.5, "graffit night=$isNight: functional text")
            assertTrue(ColorUtils.calculateContrast(colors.get(ColorType.ACTION_KEY_ICON),
                colors.get(ColorType.ACTION_KEY_BACKGROUND)) >= 2.5, "graffit night=$isNight: action key")
        }
    }

    @Test fun photoSettingsAreInTheName() {
        val photo = PhotoTheme("1735", 0.55f, 0.1f)
        assertEquals(photo, PhotoTheme.parse(photo.name))
        assertNull(PhotoTheme.parse("photo:../x:40:50"))
        assertNull(PhotoTheme.parse("dark"))
        // a theme without its photo is dark, and does not crash
        val context = Robolectric.setupService(LatinIME::class.java)
        val colors = KeyboardTheme.getColorsOfTheme(photo.name, context, false, true)
        assertEquals(KeyboardTheme.getColorsOfTheme("dark", context, false, true).get(ColorType.KEY_BACKGROUND), colors.get(ColorType.KEY_BACKGROUND))
        assertNotEquals(0, colors.get(ColorType.KEY_TEXT))
    }
}
