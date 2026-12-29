// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin

import helium314.keyboard.ShadowInputMethodManager2
import helium314.keyboard.latin.settings.isFloatingKeyboardEnabled
import helium314.keyboard.latin.settings.setFloatingKeyboardEnabled
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(shadows = [ShadowInputMethodManager2::class])
class FloatingTest {
    private val context = Robolectric.setupService(LatinIME::class.java)

    @Test fun floatsInRemoteDesktopsAtFirst() {
        assertTrue(isFloatingKeyboardEnabled(context, "com.carriez.flutter_hbb"))
        assertFalse(isFloatingKeyboardEnabled(context, "org.telegram.messenger"))
        assertFalse(isFloatingKeyboardEnabled(context, null))
    }

    @Test fun everyAppRemembersItsOwn() {
        setFloatingKeyboardEnabled(context, "com.carriez.flutter_hbb", false)
        setFloatingKeyboardEnabled(context, "org.telegram.messenger", true)
        assertFalse(isFloatingKeyboardEnabled(context, "com.carriez.flutter_hbb"))
        assertTrue(isFloatingKeyboardEnabled(context, "org.telegram.messenger"))
        assertFalse(isFloatingKeyboardEnabled(context, "com.android.chrome"))
    }
}
