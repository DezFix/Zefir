// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.text.style.SuggestionSpan
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.TextView
import android.view.accessibility.AccessibilityNodeInfo
import android.view.inspector.WindowInspector
import androidx.core.content.edit
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import helium314.keyboard.keyboard.KeyboardSwitcher
import helium314.keyboard.keyboard.KeyboardTheme
import helium314.keyboard.keyboard.PictureTheme
import helium314.keyboard.keyboard.ThemePhotos
import helium314.keyboard.keyboard.internal.keyboard_parser.floris.KeyCode
import helium314.keyboard.latin.LatinIME
import helium314.keyboard.latin.R
import helium314.keyboard.latin.RichInputMethodManager
import helium314.keyboard.latin.Screenshots
import helium314.keyboard.latin.database.ClipboardDao
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.settings.setFloatingKeyboardEnabled
import helium314.keyboard.latin.spellcheck.AndroidSpellCheckerService
import helium314.keyboard.latin.utils.SubtypeSettings
import helium314.keyboard.latin.utils.ToolbarKey
import helium314.keyboard.latin.utils.getEnabledToolbarKeys
import helium314.keyboard.latin.utils.locale
import helium314.keyboard.latin.utils.prefs
import helium314.keyboard.latin.voice.VoiceModels
import helium314.keyboard.latin.voice.VoiceSession
import helium314.keyboard.latin.voice.VoiceTranscript
import helium314.keyboard.settings.SettingsActivity
import helium314.keyboard.settings.SettingsDestination
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import kotlin.math.hypot

/** Uses the real keyboard on a device or an emulator. Screenshots are left in [SCREENSHOTS]. */
@RunWith(AndroidJUnit4::class)
class DeviceTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val switcher get() = KeyboardSwitcher.getInstance()
    private var activity: Activity? = null

    private fun shell(command: String): String =
        ParcelFileDescriptor.AutoCloseInputStream(instrumentation.uiAutomation.executeShellCommand(command))
            .use { it.readBytes().decodeToString() }

    private fun screenshot(name: String) {
        SystemClock.sleep(700) // animations
        shell("mkdir -p $SCREENSHOTS")
        shell("screencap -p $SCREENSHOTS/$name.png")
    }

    private fun waitFor(what: String, seconds: Int = 20, condition: () -> Boolean) {
        val end = SystemClock.elapsedRealtime() + seconds * 1000
        while (SystemClock.elapsedRealtime() < end) {
            var isDone = false
            instrumentation.runOnMainSync { isDone = condition() }
            if (isDone) return
            SystemClock.sleep(100)
        }
        screenshot("failed-${what.replace(' ', '-')}")
        throw AssertionError("Waited too long for: $what")
    }

    private fun openField(language: String, landscape: Boolean = false): TryActivity {
        val ime = "${context.packageName}/${LatinIME::class.java.name}"
        shell("ime enable $ime")
        shell("ime set $ime")
        instrumentation.runOnMainSync {
            val subtype = SubtypeSettings.getResourceSubtypesForLocale(Locale.forLanguageTag(language)).first()
            SubtypeSettings.addEnabledSubtype(context.prefs(), subtype)
            SubtypeSettings.setSelectedSubtype(context.prefs(), subtype)
        }
        val opened = instrumentation.startActivitySync(
            Intent(context, TryActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("landscape", landscape)) as TryActivity
        activity = opened
        waitFor("the keyboard") { switcher.mainKeyboardView?.isShown == true && switcher.keyboard != null }
        instrumentation.runOnMainSync {
            val latinIme = switcher.mainKeyboardView!!.let { LatinImeHolder.find(switcher) }
            SubtypeSettings.getEnabledSubtypes(false).first { it.locale().toLanguageTag() == language }
                .let { latinIme.switchToSubtype(it) }
        }
        waitFor("the layout for $language") {
            RichInputMethodManager.getInstance().currentSubtypeLocale.toLanguageTag() == language
                    && switcher.keyboard?.mId?.subtype?.locale?.toLanguageTag() == language
        }
        SystemClock.sleep(1000)
        return opened
    }

    @After fun close() {
        activity?.finish()
        shell("cmd uimode night no")
    }

    private fun inject(action: Int, x: Float, y: Float, start: Long) {
        val event = MotionEvent.obtain(start, SystemClock.uptimeMillis(), action, x, y, 0)
        event.source = InputDevice.SOURCE_TOUCHSCREEN
        assertTrue(instrumentation.uiAutomation.injectInputEvent(event, true))
        event.recycle()
    }

    private fun tap(x: Float, y: Float) {
        val start = SystemClock.uptimeMillis()
        inject(MotionEvent.ACTION_DOWN, x, y, start)
        SystemClock.sleep(40)
        inject(MotionEvent.ACTION_UP, x, y, start)
        SystemClock.sleep(80)
    }

    private fun View.center(): Pair<Float, Float> {
        val position = IntArray(2)
        getLocationOnScreen(position)
        return position[0] + width / 2f to position[1] + height / 2f
    }

    private fun keyCenter(code: Int): Pair<Float, Float> {
        val view = switcher.mainKeyboardView!!
        val key = switcher.keyboard!!.sortedKeys.first { it.code == code || Character.toLowerCase(it.code) == code }
        val position = IntArray(2)
        view.getLocationOnScreen(position)
        return position[0] + view.paddingLeft + key.x + key.width / 2f to position[1] + view.paddingTop + key.y + key.height / 2f
    }

    private fun tapKey(code: Int) = keyCenter(code).let { (x, y) -> tap(x, y) }

    private fun glide(word: String) {
        val corners = word.map { keyCenter(it.code) }
        val start = SystemClock.uptimeMillis()
        inject(MotionEvent.ACTION_DOWN, corners[0].first, corners[0].second, start)
        corners.zipWithNext().forEach { (a, b) ->
            val steps = (hypot(b.first - a.first, b.second - a.second) / 25).toInt().coerceAtLeast(1)
            for (i in 1..steps) {
                inject(MotionEvent.ACTION_MOVE, a.first + (b.first - a.first) * i / steps, a.second + (b.second - a.second) * i / steps, start)
                SystemClock.sleep(8)
            }
        }
        inject(MotionEvent.ACTION_UP, corners.last().first, corners.last().second, start)
    }

    private fun TryActivity.waitForText(expected: String) = waitFor("text $expected") { field.text.toString() == expected }

    @Test fun typesAndGlidesInRussian() {
        val activity = openField("ru")
        screenshot("russian")
        glide("привет")
        activity.waitForText("Привет")
        screenshot("russian-glide")
        glide("клавиатура")
        activity.waitForText("Привет клавиатура")
        tapKey(KeyCode.DELETE)
        waitFor("deleting") { activity.field.text.length < "Привет клавиатура".length }
    }

    @Test fun typesAndGlidesInEnglish() {
        val activity = openField("en-US")
        "hello".forEach { tapKey(it.code) }
        tapKey(' '.code)
        activity.waitForText("Hello ")
        glide("keyboard")
        activity.waitForText("Hello keyboard")
        screenshot("english")
    }

    @Test fun glidesInUkrainian() {
        val activity = openField("uk")
        glide("дякую")
        // the dictionary is huge, reading it for the first time takes long on an emulator
        SystemClock.sleep(5000)
        if (activity.field.text.isEmpty()) {
            waitFor("ukrainian words", 90) { !GlideWorker.isBusy() }
            glide("дякую")
        }
        activity.waitForText("Дякую")
    }

    /** Long press on a Russian letter offers the Ukrainian one first. */
    @Test fun ukrainianLettersOnRussianLayout() {
        val activity = openField("ru")
        var expected = ""
        for ((key, letter) in listOf('ы' to 'і', 'э' to 'є', 'х' to 'ъ', 'и' to 'і')) {
            val (x, y) = keyCenter(key.code)
            val start = SystemClock.uptimeMillis()
            inject(MotionEvent.ACTION_DOWN, x, y, start)
            SystemClock.sleep(900)
            if (key == 'ы') screenshot("russian-popup")
            inject(MotionEvent.ACTION_UP, x, y, start)
            expected += letter
            waitFor("text $expected") { activity.field.text.toString().equals(expected, true) }
        }
    }

    /** Long press on є types the apostrophe, which is much more frequent than the stressed letter. */
    @Test fun ukrainianApostrophe() {
        val activity = openField("uk")
        val (x, y) = keyCenter('є'.code)
        val start = SystemClock.uptimeMillis()
        inject(MotionEvent.ACTION_DOWN, x, y, start)
        SystemClock.sleep(900)
        screenshot("ukrainian-apostrophe")
        inject(MotionEvent.ACTION_UP, x, y, start)
        activity.waitForText("'")
    }

    private fun longPress(code: Int) {
        val (x, y) = keyCenter(code)
        val start = SystemClock.uptimeMillis()
        inject(MotionEvent.ACTION_DOWN, x, y, start)
        SystemClock.sleep(900)
        if (code == ','.code) screenshot("comma-popup")
        inject(MotionEvent.ACTION_UP, x, y, start)
        SystemClock.sleep(300)
    }

    private fun key(code: Int) = switcher.keyboard!!.sortedKeys.first { it.code == code || Character.toLowerCase(it.code) == code }

    /** What is shown on a key is what a long press types. */
    @Test fun symbolsOnLetters() {
        var activity = openField("ru")
        for ((letter, symbol) in listOf('ф' to "@", 'а' to "_", 'р' to "-", 'я' to "*", 'т' to "!")) {
            assertEquals(symbol, key(letter.code).hintLabel)
            instrumentation.runOnMainSync { activity.field.setText("") }
            SystemClock.sleep(500)
            longPress(letter.code)
            activity.waitForText(symbol)
        }
        assertEquals("і", key('ы'.code).hintLabel?.lowercase())
        activity.finish()
        activity = openField("uk")
        screenshot("ukrainian")
        assertEquals("_", key('а'.code).hintLabel)
        assertEquals("'", key('є'.code).hintLabel)
        longPress('а'.code)
        activity.waitForText("_")
        activity.finish()
        openField("en-US")
        screenshot("english-hints")
        assertEquals("@", key('a'.code).hintLabel)
    }

    /** A long press on the comma opens emoji, the symbols have no arrows key. */
    @Test fun commaAndSymbolsPage() {
        openField("ru")
        longPress(','.code)
        waitFor("emoji") { switcher.isShowingEmojiPalettes }
        pressCode(KeyCode.ALPHA)
        waitFor("letters") { !switcher.isShowingEmojiPalettes }
        SystemClock.sleep(500)
        pressCode(KeyCode.SYMBOL)
        waitFor("symbols") { switcher.keyboard!!.sortedKeys.any { it.code == '5'.code } }
        screenshot("symbols")
        assertFalse(switcher.keyboard!!.sortedKeys.any { it.code == KeyCode.DPAD })
        pressCode(KeyCode.ALPHA)
    }

    private fun findText(view: View?, text: String): View? {
        if (view is TextView && view.isShown && view.text.toString() == text) return view
        if (view is ViewGroup) for (i in 0 until view.childCount) findText(view.getChildAt(i), text)?.let { return it }
        return null
    }

    private fun tapText(text: String) {
        waitFor("the part $text") { findText(switcher.mainKeyboardView?.rootView, text) != null }
        SystemClock.sleep(500)
        val (x, y) = findText(switcher.mainKeyboardView!!.rootView, text)!!.center()
        tap(x, y)
    }

    /** Types a word with a mistake, taps it and tells whether Android has opened its window with corrections. */
    private fun correctionsWindowOpens(picture: String): Boolean {
        val activity = openField("ru")
        val field = activity.field
        instrumentation.runOnMainSync { field.setText("превктик мир "); field.setSelection(field.length()) }
        // The word has to be underlined in any case. Android starts the spell checker on the first text
        // and only asks it about the words after the next change, so go on typing.
        var changed = SystemClock.elapsedRealtime()
        waitFor("the red underline", 60) {
            if (SystemClock.elapsedRealtime() - changed > 3000) {
                changed = SystemClock.elapsedRealtime()
                field.append("мир ")
            }
            field.text.getSpans(0, 8, SuggestionSpan::class.java).any { it.flags and SuggestionSpan.FLAG_MISSPELLED != 0 }
        }
        val position = IntArray(2)
        field.getLocationOnScreen(position)
        val line = field.layout
        tap(position[0] + field.totalPaddingLeft + line.getPrimaryHorizontal(4),
            position[1] + field.totalPaddingTop + (line.getLineTop(0) + line.getLineBottom(0)) / 2f)
        SystemClock.sleep(2000)
        screenshot(picture)
        val delete = context.resources.getIdentifier("deleteButton", "id", "android")
        assertTrue("no id of the button", delete != 0)
        var isOpen = false
        instrumentation.runOnMainSync {
            assertTrue("the tap missed the word", field.selectionStart in 0..8)
            isOpen = WindowInspector.getGlobalWindowViews().any { it.findViewById<View>(delete)?.isShown == true }
        }
        instrumentation.runOnMainSync { activity.finish() }
        SystemClock.sleep(1000)
        return isOpen
    }

    /** Android's window with corrections covers the keyboard and is hard to read, so it's off unless switched on. */
    @Test fun noCorrectionsWindow() {
        val names = listOf("spell_checker_enabled", "selected_spell_checker", "selected_spell_checker_subtype")
        val old = names.map { shell("settings get secure $it").trim() }
        shell("settings put secure spell_checker_enabled 1")
        shell("settings put secure selected_spell_checker ${context.packageName}/${AndroidSpellCheckerService::class.java.name}")
        shell("settings put secure selected_spell_checker_subtype 0")
        try {
            context.prefs().edit(true) { putBoolean(Settings.PREF_SPELLCHECK_SUGGEST, true) }
            assertTrue("the window is expected when switched on", correctionsWindowOpens("corrections-on"))
            context.prefs().edit(true) { remove(Settings.PREF_SPELLCHECK_SUGGEST) }
            assertFalse("the window is not expected", correctionsWindowOpens("corrections-off"))
        } finally {
            context.prefs().edit(true) { remove(Settings.PREF_SPELLCHECK_SUGGEST) }
            names.zip(old).forEach { (name, value) ->
                shell(if (value == "null") "settings delete secure $name" else "settings put secure $name $value")
            }
        }
    }

    @Test fun partsOfCopiedText() {
        context.prefs().edit(true) { putBoolean(Settings.PREF_CLIPBOARD_SCREENSHOTS_OFFERED, true) } // the usual state
        try {
            val activity = openField("uk")
            val copied = "Оплата на картку 4149 4993 1234 5678, деталі: https://example.com/pay?id=5. Телефон 067 123 45 67"
            instrumentation.runOnMainSync {
                (activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                    .setPrimaryClip(ClipData.newPlainText("", copied))
            }
            waitFor("the copied text") { ClipboardDao.getInstance(context)!!.getAll().any { it.text == copied } }
            // usually the text is copied before the keyboard opens
            instrumentation.runOnMainSync { LatinImeHolder.find(switcher).setNeutralSuggestionStrip() }
            waitFor("the suggested parts") { findText(switcher.mainKeyboardView?.rootView, "4149499312345678") != null }
            screenshot("clipboard-parts-suggestion")
            tapText("4149499312345678")
            activity.waitForText("4149499312345678")
            instrumentation.runOnMainSync { activity.field.setText("") }
            SystemClock.sleep(1500) // the changed field brings the letters back
            pressCode(KeyCode.CLIPBOARD)
            waitFor("the parts in the history") { findText(switcher.mainKeyboardView?.rootView, "0671234567") != null }
            screenshot("clipboard-parts-history")
            tapText("example.com/pay?id=5")
            activity.waitForText("https://example.com/pay?id=5")
            pressCode(KeyCode.ALPHA)
        } finally {
            context.prefs().edit(true) { remove(Settings.PREF_CLIPBOARD_SCREENSHOTS_OFFERED) }
            instrumentation.runOnMainSync { ClipboardDao.getInstance(context)!!.clearNonPinned() }
        }
    }

    @Test fun darkTheme() {
        shell("cmd uimode night yes")
        SystemClock.sleep(1500)
        openField("ru")
        screenshot("russian-dark")
    }

    @Test fun microphoneKey() {
        try {
            dictate("ru", 'а', "voice")
        } finally {
            instrumentation.runOnMainSync { setMessagesLanguage("en-US") }
        }
    }

    /** The running keyboard gets the language of the phone only when it starts, so change it directly. */
    @Suppress("DEPRECATION")
    private fun setMessagesLanguage(language: String) {
        val resources = LatinImeHolder.find(switcher).resources
        val configuration = Configuration(resources.configuration)
        configuration.setLocale(Locale.forLanguageTag(language))
        resources.updateConfiguration(configuration, resources.displayMetrics)
    }

    private fun dictate(language: String, letter: Char, picture: String) {
        shell("pm grant ${context.packageName} ${Manifest.permission.RECORD_AUDIO}")
        val activity = openField(language)
        var key: View? = null
        instrumentation.runOnMainSync {
            key = activity.window.decorView.let { switcher.mainKeyboardView!!.rootView }
                .findViewById<View>(R.id.pinned_keys).findViewWithTag(ToolbarKey.VOICE)
        }
        assertNotNull("no microphone key", key)
        assertTrue(key!!.isShown)
        val (x, y) = key.center()
        instrumentation.runOnMainSync { setMessagesLanguage(language) }
        tap(x, y)
        waitFor("listening") { LatinImeHolder.isListening(switcher) }
        SystemClock.sleep(5000) // loading the model
        screenshot(picture)
        // typing stops the dictation
        tapKey(letter.code)
        waitFor("the end of listening") { !LatinImeHolder.isListening(switcher) }
        waitFor("typed letter") { activity.field.text.toString().endsWith(letter, true) }
    }

    /** The same pictures as in Russian, for the English README. */
    @Test fun englishPictures() {
        val field = openField("en-US")
        val (x, y) = keyCenter('a'.code)
        val start = SystemClock.uptimeMillis()
        inject(MotionEvent.ACTION_DOWN, x, y, start)
        SystemClock.sleep(900)
        screenshot("english-popup")
        inject(MotionEvent.ACTION_UP, x, y, start)
        waitFor("a letter of the popup") { field.field.text.isNotEmpty() }
        field.finish()
        dictate("en-US", 'a', "english-voice")
        activity?.finish()

        val before = context.prefs().all.toMap()
        val settings = openSettings()
        changeLook(settings, "english-look")
        assertEquals("changed before Apply", before, context.prefs().all.toMap())
        settings.finish()

        shell("cmd uimode night yes")
        SystemClock.sleep(1500)
        openField("en-US")
        screenshot("english-dark")
    }

    @Test fun settings() {
        val intent = Intent(context, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        activity = instrumentation.startActivitySync(intent)
        SystemClock.sleep(2000)
        screenshot("settings")
        assertNotNull(find(instrumentation.uiAutomation.rootInActiveWindow) { it.text?.toString() == context.getString(R.string.check_updates) })
        SettingsDestination.navigateTo(SettingsDestination.Voice)
        SystemClock.sleep(2000)
        screenshot("settings-voice")
    }

    private fun find(node: AccessibilityNodeInfo?, matches: (AccessibilityNodeInfo) -> Boolean): AccessibilityNodeInfo? {
        if (node == null || matches(node)) return node
        for (i in 0 until node.childCount) find(node.getChild(i), matches)?.let { return it }
        return null
    }

    /** Taps the control on the settings screen, [position] is a part of its width. */
    private fun tapControl(name: String, position: Float = 0.5f) {
        val bounds = Rect()
        val end = SystemClock.elapsedRealtime() + 10_000
        while (bounds.isEmpty && SystemClock.elapsedRealtime() < end) {
            SystemClock.sleep(300)
            // the slider has its name only as a description
            find(instrumentation.uiAutomation.rootInActiveWindow) {
                if (position == 0.5f) it.text?.toString() == name || it.contentDescription?.toString() == name
                else it.contentDescription?.toString() == name
            }?.getBoundsInScreen(bounds)
        }
        if (bounds.isEmpty) screenshot("failed-look")
        assertFalse("no $name on the screen", bounds.isEmpty)
        tap(bounds.left + bounds.width() * position, bounds.exactCenterY())
        SystemClock.sleep(500)
    }

    private fun swipeUp() {
        val start = SystemClock.uptimeMillis()
        inject(MotionEvent.ACTION_DOWN, 540f, 1300f, start)
        for (i in 1..20) {
            inject(MotionEvent.ACTION_MOVE, 540f, 1300f - i * 35, start)
            SystemClock.sleep(15)
        }
        SystemClock.sleep(200) // no fling
        inject(MotionEvent.ACTION_UP, 540f, 600f, start)
        SystemClock.sleep(300)
    }

    /** The finger moves by a part of the width of the key while it taps. */
    private fun slippedTap(code: Int, dx: Float, dy: Float) {
        val (x, y) = keyCenter(code)
        val width = switcher.keyboard!!.mMostCommonKeyWidth
        val start = SystemClock.uptimeMillis()
        inject(MotionEvent.ACTION_DOWN, x, y, start)
        for (i in 1..4) {
            SystemClock.sleep(15)
            inject(MotionEvent.ACTION_MOVE, x + dx * width * i / 4, y + dy * width * i / 4, start)
        }
        inject(MotionEvent.ACTION_UP, x + dx * width, y + dy * width, start)
        SystemClock.sleep(900) // not fast typing, which has its own protection
    }

    /** A finger that slips a little must not lose the key. */
    @Test fun slippedTaps() {
        val activity = openField("ru")
        slippedTap('д'.code, 0.7f, 0f)
        activity.waitForText("Д")
        slippedTap('а'.code, -0.5f, 0.5f)
        activity.waitForText("Да")
        slippedTap(' '.code, 0f, -0.5f)
        activity.waitForText("Да ")
        slippedTap(KeyCode.DELETE, 0.45f, 0f)
        activity.waitForText("Да")
        tapKey(switcher.keyboard!!.sortedKeys.first { it.code == KeyCode.SYMBOL_ALPHA || it.code == KeyCode.SYMBOL }.code)
        waitFor("symbols") { switcher.keyboard!!.sortedKeys.any { it.code == '5'.code } }
        slippedTap('5'.code, 0.8f, 0f)
        activity.waitForText("Да5")
    }

    /** The own photo and pictures behind the keys. */
    @Test fun pictureThemes() {
        val prefs = context.prefs()
        val before = prefs.getString(Settings.PREF_THEME_COLORS, null)
        val borders = prefs.all[Settings.PREF_THEME_KEY_BORDERS]
        val picture = Bitmap.createBitmap(1200, 1600, Bitmap.Config.ARGB_8888)
        Canvas(picture).apply {
            drawColor(Color.rgb(220, 120, 60))
            drawCircle(600f, 800f, 300f, Paint().apply { color = Color.rgb(60, 140, 220) })
        }
        val file = File(context.cacheDir, "photo.png")
        file.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val photo = ThemePhotos.add(context, Uri.fromFile(file))
        assertNotNull(photo)
        try {
            for ((name, theme) in listOf("photo" to photo!!.name, "sea" to "scene_sea", "city" to "scene_city", "sunset" to "gradient_sunset")) {
                assertNotNull(theme, PictureTheme.find(theme, context))
                prefs.edit(true) {
                    putString(Settings.PREF_THEME_COLORS, theme)
                    putBoolean(Settings.PREF_THEME_KEY_BORDERS, name != "sea")
                }
                instrumentation.runOnMainSync { switcher.setThemeNeedsReload() }
                for ((language, prefix) in listOf("ru" to "", "en-US" to "english-")) {
                    if (name == "photo" && language != "ru") continue
                    openField(language)
                    screenshot("${prefix}theme-$name")
                    activity?.finish()
                    SystemClock.sleep(500)
                }
            }
            ThemePhotos.delete(context, photo.id)
            assertNull(PictureTheme.find(photo.name, context))
        } finally {
            prefs.edit(true) {
                if (before == null) remove(Settings.PREF_THEME_COLORS) else putString(Settings.PREF_THEME_COLORS, before)
                if (borders == null) remove(Settings.PREF_THEME_KEY_BORDERS) else putBoolean(Settings.PREF_THEME_KEY_BORDERS, borders as Boolean)
            }
            instrumentation.runOnMainSync { switcher.setThemeNeedsReload() }
        }
    }

    /** The color above the icon of the enter key, inside of any shape of the key. */
    private fun enterColor(): Int {
        val (x, y) = keyCenter(switcher.keyboard!!.sortedKeys.first { it.hasActionKeyBackground() }.code)
        val up = 14.5f * context.resources.displayMetrics.density
        return instrumentation.uiAutomation.takeScreenshot().getPixel(x.toInt(), (y - up).toInt())
    }

    /** The enter key has to be visible with and without the borders of the keys. */
    @Test fun graffitStyle() {
        val prefs = context.prefs()
        val before = prefs.all.toMap()
        val wrong = mutableListOf<String>()
        try {
            for (night in listOf(false, true)) for (borders in listOf(true, false)) {
                shell("cmd uimode night ${if (night) "yes" else "no"}")
                prefs.edit(true) {
                    putString(Settings.PREF_THEME_STYLE, KeyboardTheme.STYLE_GRAFFIT)
                    putString(Settings.PREF_THEME_COLORS, KeyboardTheme.THEME_GRAFFIT)
                    putString(Settings.PREF_THEME_COLORS_NIGHT, KeyboardTheme.THEME_GRAFFIT)
                    putBoolean(Settings.PREF_THEME_KEY_BORDERS, borders)
                }
                SystemClock.sleep(1500)
                instrumentation.runOnMainSync { switcher.setThemeNeedsReload() }
                openField("ru")
                val name = "graffit-${if (night) "dark" else "light"}-${if (borders) "borders" else "no-borders"}"
                screenshot(name)
                val expected = Color.parseColor(if (night) "#5E97F6" else "#1A73E8")
                val color = enterColor()
                if (color != expected) wrong.add("$name: ${Integer.toHexString(color)}")
                activity?.finish()
                val settings = openSettings()
                tapControl(settings.getString(R.string.look_title))
                SystemClock.sleep(1000)
                screenshot("$name-model")
                settings.finish()
                SystemClock.sleep(500)
            }
            assertEquals("the enter key has no background", emptyList<String>(), wrong)
        } finally {
            shell("cmd uimode night no")
            prefs.edit(true) {
                for (key in listOf(Settings.PREF_THEME_STYLE, Settings.PREF_THEME_COLORS, Settings.PREF_THEME_COLORS_NIGHT))
                    (before[key] as String?).let { if (it == null) remove(key) else putString(key, it) }
                (before[Settings.PREF_THEME_KEY_BORDERS] as Boolean?).let {
                    if (it == null) remove(Settings.PREF_THEME_KEY_BORDERS) else putBoolean(Settings.PREF_THEME_KEY_BORDERS, it)
                }
            }
            instrumentation.runOnMainSync { switcher.setThemeNeedsReload() }
        }
    }

    private fun pressCode(code: Int) = instrumentation.runOnMainSync {
        LatinImeHolder.find(switcher).mKeyboardActionListener.onCodeInput(code, -1, -1, false)
    }

    private fun findInKeyboard(id: Int): View? = switcher.mainKeyboardView?.rootView?.findViewById<View>(id)?.takeIf { it.isShown }

    private fun tapInKeyboard(id: Int) {
        waitFor("view ${context.resources.getResourceEntryName(id)}") { findInKeyboard(id) != null }
        SystemClock.sleep(500)
        val (x, y) = findInKeyboard(id)!!.center()
        tap(x, y)
    }

    private fun drag(from: Pair<Float, Float>, dx: Float, dy: Float, release: Boolean = true) {
        val start = SystemClock.uptimeMillis()
        inject(MotionEvent.ACTION_DOWN, from.first, from.second, start)
        for (i in 1..20) {
            inject(MotionEvent.ACTION_MOVE, from.first + dx * i / 20, from.second + dy * i / 20, start)
            SystemClock.sleep(15)
        }
        if (release) inject(MotionEvent.ACTION_UP, from.first + dx, from.second + dy, start)
        SystemClock.sleep(1000)
    }

    private fun floatingPanel(): Rect = Rect().also { rect ->
        val position = IntArray(2)
        val panel = findInKeyboard(R.id.main_keyboard_frame)!!
        panel.getLocationOnScreen(position)
        rect.set(position[0], position[1], position[0] + panel.width, position[1] + panel.height)
    }

    private fun clearFloating() = context.prefs().edit(true) {
        context.prefs().all.keys.filter { it.startsWith("floating_") }.forEach { remove(it) }
    }

    private fun type(activity: TryActivity, text: String) {
        val before = activity.field.text.toString()
        text.forEach { tapKey(it.code) }
        waitFor("typing $text") { activity.field.text.toString().equals(before + text, true) }
    }

    /** The app keeps the whole screen, the keyboard is moved, resized, made see-through and put back. */
    @Test fun floatingKeyboard() {
        clearFloating()
        try {
            val activity = openField("ru")
            val screen = context.resources.displayMetrics
            // the system always leaves the place for its own bar with the button that hides the keyboard
            fun hasWholeScreen(shown: TryActivity = activity) =
                shown.field.rootWindowInsets.getInsets(WindowInsets.Type.ime()).bottom <= 60 * screen.density
            assertFalse("the usual keyboard takes a part of the app", hasWholeScreen())
            pressCode(KeyCode.TOGGLE_FLOATING_WINDOW)
            waitFor("the floating keyboard") { findInKeyboard(R.id.drag_handle) != null }
            waitFor("the whole screen for the app") { hasWholeScreen() }
            SystemClock.sleep(1000)
            screenshot("floating")
            type(activity, "мир")

            // by the empty part of the bar and by a button
            val first = floatingPanel()
            drag(findInKeyboard(R.id.drag_handle)!!.center(), 0f, -500f)
            val second = floatingPanel()
            assertTrue("moved from $first to $second", first.top - second.top in 450..550)
            drag(findInKeyboard(R.id.fade_button)!!.center(), -1000f, 0f)
            val third = floatingPanel()
            assertTrue("moved from $second to $third", third.left < second.left && third.left >= 0)
            type(activity, "ок")

            // the screen next to the keyboard belongs to the app
            instrumentation.runOnMainSync { activity.field.setSelection(activity.field.length()) }
            val field = IntArray(2)
            activity.field.getLocationOnScreen(field)
            tap(field[0] + activity.field.totalPaddingLeft + 1f, field[1] + activity.field.totalPaddingTop + 20f)
            waitFor("the tap in the app") { activity.field.selectionStart == 0 }
            instrumentation.runOnMainSync { activity.field.setSelection(activity.field.length()) }

            drag(findInKeyboard(R.id.resize_handle)!!.center(), -200f, -100f)
            val smaller = floatingPanel()
            assertTrue("resized from $third to $smaller", third.width() - smaller.width() in 150..250 && third.height() - smaller.height() in 60..140)
            type(activity, "да")
            screenshot("floating-small")

            tapInKeyboard(R.id.fade_button)
            screenshot("floating-faded")
            assertTrue((findInKeyboard(R.id.main_keyboard_frame)!!.parent as View).alpha < 1)
            tapInKeyboard(R.id.fade_button)
            pressCode(KeyCode.EMOJI)
            SystemClock.sleep(1500)
            screenshot("floating-emoji")
            pressCode(KeyCode.ALPHA)

            tapInKeyboard(R.id.dock_button)
            waitFor("the usual keyboard") { findInKeyboard(R.id.drag_handle) == null && !hasWholeScreen() }
            assertEquals(screen.widthPixels, switcher.mainKeyboardView!!.width)
            screenshot("floating-docked")
            type(activity, "мы")

            // the app remembers it
            pressCode(KeyCode.TOGGLE_FLOATING_WINDOW)
            waitFor("floating again") { findInKeyboard(R.id.drag_handle) != null }
            instrumentation.runOnMainSync { activity.finish() }
            SystemClock.sleep(1500)
            val next = openField("ru")
            waitFor("floating by itself") { findInKeyboard(R.id.drag_handle) != null && hasWholeScreen(next) }
            type(next, "мир")

            // another app has its own, the same keyboard changes when the field changes
            instrumentation.runOnMainSync { next.finish() }
            SystemClock.sleep(1500)
            setFloatingKeyboardEnabled(context, context.packageName, false)
            val usual = openField("ru")
            waitFor("the usual keyboard by itself") {
                findInKeyboard(R.id.drag_handle) == null && switcher.mainKeyboardView!!.width == screen.widthPixels
            }
            type(usual, "мир")
        } finally {
            clearFloating()
        }
    }

    /** As in a remote desktop, where it floats without pressing anything. */
    @Test fun floatingInLandscape() {
        clearFloating()
        try {
            setFloatingKeyboardEnabled(context, context.packageName, true)
            val activity = openField("ru", landscape = true)
            waitFor("the floating keyboard in landscape") {
                findInKeyboard(R.id.drag_handle) != null && activity.field.width > activity.field.height
                        && switcher.mainKeyboardView!!.width < activity.field.width * 0.6
            }
            SystemClock.sleep(1000)
            screenshot("floating-landscape")
            type(activity, "мир")
            val panel = floatingPanel()
            drag(findInKeyboard(R.id.drag_handle)!!.center(), 3000f, 0f)
            val right = floatingPanel()
            assertTrue("moved from $panel to $right", right.left > panel.left)
            type(activity, "ок")
            // over the bottom of the screen
            drag(findInKeyboard(R.id.drag_handle)!!.center(), 0f, -200f)
            val (x, y) = findInKeyboard(R.id.drag_handle)!!.center()
            drag(x to y, 0f, activity.windowManager.currentWindowMetrics.bounds.height() - y - 5)
            waitFor("the usual keyboard") { findInKeyboard(R.id.drag_handle) == null }
        } finally {
            clearFloating()
        }
    }

    @Test fun screenshotsInClipboard() {
        val prefs = context.prefs()
        prefs.edit(true) { remove(Settings.PREF_CLIPBOARD_SCREENSHOTS); remove(Settings.PREF_CLIPBOARD_SCREENSHOTS_OFFERED) }
        shell("pm grant ${context.packageName} ${Screenshots.permission}")
        shell("mkdir -p /sdcard/Pictures/Screenshots")
        fun takeScreenshot(name: String) {
            val path = "/sdcard/Pictures/Screenshots/Screenshot_$name.png"
            shell("screencap -p $path")
            shell("content call --uri content://media/ --method scan_file --arg $path")
        }
        fun pictures() = ClipboardDao.getInstance(context)!!.getAll().count { it.filename != null }
        try {
            val activity = openField("ru")
            takeScreenshot("before")
            pressCode(KeyCode.CLIPBOARD)
            SystemClock.sleep(2000)
            assertEquals("not turned on yet", 0, pictures())
            screenshot("clipboard-offer")
            tapInKeyboard(R.id.clipboard_screenshots_offer_enable)
            waitFor("the first screenshot") { pictures() == 1 }
            assertNull(findInKeyboard(R.id.clipboard_screenshots_offer))
            screenshot("clipboard-screenshots")
            pressCode(KeyCode.ALPHA)
            takeScreenshot("after")
            waitFor("the second screenshot") { pictures() == 2 }
            waitFor("the suggestion") { findInKeyboard(R.id.clipboard_suggestion_image) != null }
            screenshot("screenshot-suggestion")
            tapInKeyboard(R.id.clipboard_suggestion_image)
            waitFor("the pasted picture") { activity.image != null }
        } finally {
            shell("rm -f /sdcard/Pictures/Screenshots/Screenshot_before.png")
            shell("rm -f /sdcard/Pictures/Screenshots/Screenshot_after.png")
            prefs.edit(true) { remove(Settings.PREF_CLIPBOARD_SCREENSHOTS); remove(Settings.PREF_CLIPBOARD_SCREENSHOTS_OFFERED) }
            instrumentation.runOnMainSync { ClipboardDao.getInstance(context)!!.clearNonPinned() }
        }
    }

    private fun openSettings(): Activity = instrumentation.startActivitySync(
        Intent(context, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)).also { activity = it }

    /** Changes something on every tab, but does not apply it. */
    private fun changeLook(settings: Activity, picture: String) {
        fun string(id: Int) = settings.getString(id)
        tapControl(string(R.string.look_title))
        SystemClock.sleep(1000)
        screenshot(picture)
        tapControl(string(R.string.look_height), 0.15f)
        tapControl(string(R.string.number_row))
        screenshot("$picture-size")
        tapControl(string(R.string.look_tab_buttons))
        tapControl(string(R.string.undo))
        screenshot("$picture-buttons")
        tapControl(string(R.string.look_tab_themes))
        screenshot("$picture-themes")
        swipeUp()
        screenshot("$picture-themes-2")
        swipeUp()
        tapControl(string(R.string.theme_name_scene_mountains))
        screenshot("$picture-themes-3")
    }

    /** The model shows a change at once, the keyboard only after "Apply". */
    @Test fun look() {
        openField("ru")
        val oldHeight = switcher.keyboard!!.mOccupiedHeight
        assertFalse(switcher.keyboard!!.sortedKeys.any { it.code == '1'.code })
        activity?.finish()
        shell("cmd locale set-app-locales ${context.packageName} --locales ru")
        SystemClock.sleep(1000)
        val prefs = context.prefs()
        val before = prefs.all.toMap()
        try {
            val settings = openSettings()
            changeLook(settings, "look")
            for (i in 4..5) { swipeUp(); screenshot("look-themes-$i") }
            assertEquals("changed before Apply", before, prefs.all.toMap())
            tapControl(settings.getString(R.string.look_apply))
            assertTrue(prefs.getBoolean(Settings.PREF_SHOW_NUMBER_ROW, false))
            assertFalse(getEnabledToolbarKeys(prefs).contains(ToolbarKey.UNDO))
            assertEquals("scene_mountains", prefs.getString(Settings.PREF_THEME_COLORS, null))
            screenshot("look-applied")
            settings.finish()
            openField("ru")
            screenshot("russian-low-with-numbers")
            assertTrue("no number row", switcher.keyboard!!.sortedKeys.any { it.code == '1'.code })
            // five rows are lower than four were
            assertTrue("${switcher.keyboard!!.mOccupiedHeight} of $oldHeight", switcher.keyboard!!.mOccupiedHeight < oldHeight)
        } finally {
            shell("cmd locale set-app-locales ${context.packageName} --locales ")
            prefs.edit(true) {
                (prefs.all.keys - before.keys).forEach { remove(it) }
            }
            instrumentation.runOnMainSync { switcher.setThemeNeedsReload() }
        }
    }

    /** Recordings from FLEURS, see assets/speech/README.md */
    private fun recognize(language: String): String {
        val wav = instrumentation.context.assets.open("speech/$language.wav").use { it.readBytes() }
        val shorts = ByteBuffer.wrap(wav, 44, wav.size - 44).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        val samples = FloatArray(shorts.remaining()) { shorts.get(it) / 32768f }
        val (model, code) = VoiceModels.find(context, Locale.forLanguageTag(language))!!
        assertEquals(language, code)
        val start = SystemClock.elapsedRealtime()
        val events = VoiceSession.recognize(context, model, code, samples)
        val transcript = VoiceTranscript("", code)
        val text = events.joinToString("") { transcript.update(it).commit }
        shell("log -t ZefirTest '$language: ${SystemClock.elapsedRealtime() - start} ms for ${samples.size / 16} ms: ${text.replace("'", "")}'")
        return text
    }

    private fun assertContains(text: String, vararg words: String) =
        words.forEach { assertTrue("\"$it\" is not in \"$text\"", text.contains(it, true)) }

    @Test fun recognizesRussian() = assertContains(recognize("ru"), "первых случаях", "сезоне", "сообщено", "июле")
    @Test fun recognizesUkrainian() = assertContains(recognize("uk"), "релігія", "православне", "християнство")
    @Test fun recognizesEnglish() = assertContains(recognize("en"), "half an hour", "village")

    @Test fun hasNoInternetPermission() {
        val info = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        assertFalse(info.requestedPermissions!!.contains(Manifest.permission.INTERNET))
    }

    /** The service is not public, these tests need it only to change the language and to see the state. */
    private object LatinImeHolder {
        fun find(switcher: KeyboardSwitcher): LatinIME =
            KeyboardSwitcher::class.java.getDeclaredField("mLatinIME").apply { isAccessible = true }.get(switcher) as LatinIME

        fun isListening(switcher: KeyboardSwitcher): Boolean {
            val voice = LatinIME::class.java.getDeclaredField("mVoiceInput").apply { isAccessible = true }.get(find(switcher))
            return (voice as helium314.keyboard.latin.voice.VoiceInput).isActive
        }
    }

    private object GlideWorker {
        fun isBusy() = Thread.getAllStackTraces().any { (thread, stack) ->
            thread.name == "glide-words" && stack.any { it.className.contains("GlideTyping") }
        }
    }

    private companion object {
        const val SCREENSHOTS = "/data/local/tmp/screenshots"
    }
}
