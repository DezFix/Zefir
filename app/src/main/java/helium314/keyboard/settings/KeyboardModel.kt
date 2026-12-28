// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import helium314.keyboard.keyboard.KeyboardTheme
import helium314.keyboard.keyboard.PictureTheme
import helium314.keyboard.keyboard.internal.KeyboardIconsSet
import helium314.keyboard.latin.R
import helium314.keyboard.latin.common.ColorType
import helium314.keyboard.latin.common.Colors
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.ResourceUtils
import helium314.keyboard.latin.utils.SubtypeSettings
import helium314.keyboard.latin.utils.ToolbarKey
import helium314.keyboard.latin.utils.ToolbarMode
import helium314.keyboard.latin.utils.locale
import helium314.keyboard.latin.utils.prefs
import kotlin.math.min
import kotlin.math.sqrt

/** Picture of the keyboard with the settings of [look], which do not have to be stored.
 *  Sizes are the ones of the real keyboard, only a small screen makes all of them smaller. */
@Composable
fun KeyboardModel(look: Look, variant: LookVariant, toolbarOpen: Boolean, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val res = LocalResources.current
    val density = LocalDensity.current
    val prefs = ctx.prefs()
    val colors = remember(look.theme, look.borders, variant) {
        KeyboardTheme.getColorsOfTheme(look.theme, ctx, variant.night, look.borders)
    }
    val picture = remember(look.theme) { PictureTheme.find(look.theme, ctx) }
    val style = prefs.getString(Settings.PREF_THEME_STYLE, Defaults.PREF_THEME_STYLE)
    val rounded = style == KeyboardTheme.STYLE_ROUNDED
    val graffit = style == KeyboardTheme.STYLE_GRAFFIT
    val bottomPadding = if (graffit) R.fraction.config_keyboard_bottom_padding_graffit else R.fraction.config_keyboard_bottom_padding_holo
    val language = remember { SubtypeSettings.getSelectedSubtype(prefs).locale().language }
    val hasLanguageKey = look.languageKey && SubtypeSettings.getEnabledSubtypes(true).size > 1
    val letters = lettersFor(language)
    fun letterHint(row: Int, index: Int): Char? {
        if (!look.hints) return null
        languageHints[language]?.get(letters[row][index])?.let { return it }
        return SYMBOLS[row].getOrNull(index)?.let { if (it != '$') it else if (language == "ru") '₽' else if (language == "uk") '₴' else it }
    }

    fun defaultHeight(numberRow: Boolean) = with(density) { ResourceUtils.getDefaultKeyboardHeight(res, numberRow).toDp() }
    val stripHeight = dimensionResource(R.dimen.config_suggestions_strip_height)
    val screen = LocalConfiguration.current
    // does not depend on the look, otherwise a higher keyboard would not look higher
    val zoom = min(1f, screen.screenHeightDp.dp * 0.46f / (stripHeight + defaultHeight(false) * 1.2f))
    val width = screen.screenWidthDp.dp * zoom
    val fullHeight = defaultHeight(look.numberRow) * look.height * zoom
    val height by animateDpAsState(fullHeight)
    val bottomGap by animateDpAsState(fullHeight * res.getFraction(bottomPadding, 1, 1) * look.bottomGap)
    val gapScale = if (look.borders) Settings.readKeyGapScale(prefs, variant.landscape, variant.folded) else 1f
    val gapX = width * res.getFraction(if (graffit) R.fraction.config_key_horizontal_gap_graffit else R.fraction.config_key_horizontal_gap_holo, 1, 1) * gapScale
    val gapY = fullHeight * res.getFraction(if (graffit) R.fraction.config_key_vertical_gap_graffit else R.fraction.config_key_vertical_gap_holo, 1, 1) * gapScale
    val rowHeight = (fullHeight - fullHeight * res.getFraction(bottomPadding, 1, 1) * look.bottomGap) /
        (if (look.numberRow) 5 else 4)
    // like KeyboardView.setKeyboard
    val keySize = minOf(width / 5, rowHeight - gapY) / sqrt(look.height)
    fun Dp.toText(): TextUnit = with(density) { toSp() }
    val letterSize = (keySize * res.getFraction(R.fraction.config_key_letter_ratio_lxx, 1, 1) * look.letterSize).toText()
    val hintSize = (keySize * res.getFraction(R.fraction.config_key_hint_letter_ratio_lxx, 1, 1)).toText()
    val letterShape = RoundedCornerShape((if (rounded) 15.dp else if (graffit) 7.dp else 5.dp) * zoom)
    val functionalShape = if (rounded) CircleShape else if (graffit) RoundedCornerShape(8.5.dp * zoom) else letterShape
    val actionShape = if (graffit) CircleShape else functionalShape
    val iconSize = 24.dp * zoom

    @Composable
    fun RowScope.ModelKey(
        weight: Float, background: ColorType, shape: Shape, alwaysVisible: Boolean = false, content: @Composable BoxScope.() -> Unit = {}
    ) = Box(
        Modifier.weight(weight).fillMaxHeight().padding(horizontal = gapX / 2, vertical = gapY / 2).clip(shape)
            .background(if (look.borders || alwaysVisible) colors.color(background) else Color.Transparent),
        contentAlignment = Alignment.Center
    ) { content() }

    @Composable
    fun RowScope.LetterKey(letter: Char, hint: Char? = null, background: ColorType = ColorType.KEY_BACKGROUND) =
        ModelKey(1f, background, if (background == ColorType.KEY_BACKGROUND) letterShape else functionalShape) {
        Text(letter.toString(), color = colors.color(ColorType.KEY_TEXT), fontSize = letterSize, lineHeight = letterSize)
        if (hint != null)
            Text(hint.toString(), Modifier.align(Alignment.TopEnd).padding(top = 3.dp * zoom, end = 7.dp * zoom),
                color = colors.color(ColorType.KEY_HINT_TEXT), fontSize = hintSize, lineHeight = hintSize)
    }

    @Composable
    fun RowScope.FunctionalKey(weight: Float, icon: String) = ModelKey(weight, ColorType.FUNCTIONAL_KEY_BACKGROUND, functionalShape) {
        ModelIcon(icon, colors.color(ColorType.KEY_ICON), iconSize)
    }

    val description = stringResource(R.string.look_model)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier.width(width).clip(RoundedCornerShape(16.dp)).background(colors.color(ColorType.MAIN_BACKGROUND))
                .drawBehind { picture?.draw(drawContext.canvas.nativeCanvas, size.width, size.height) }
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                .clearAndSetSemantics { contentDescription = description }
        ) {
            Strip(look, language, colors, stripHeight * zoom, zoom, toolbarOpen)
            Column(Modifier.fillMaxWidth().height(height).padding(bottom = bottomGap)) {
                if (look.numberRow)
                    Row(Modifier.weight(1f)) { DIGITS.forEach { LetterKey(it) } }
                Row(Modifier.weight(1f)) {
                    letters[0].forEachIndexed { i, c -> LetterKey(c, (if (look.numberRow) null else DIGITS.getOrNull(i)).takeIf { look.hints } ?: letterHint(0, i)) }
                }
                Row(Modifier.weight(1f)) {
                    val space = (letters[0].length - letters[1].length) / 2f
                    if (space > 0) Spacer(Modifier.weight(space))
                    letters[1].forEachIndexed { i, c -> LetterKey(c, letterHint(1, i)) }
                    if (space > 0) Spacer(Modifier.weight(space))
                }
                Row(Modifier.weight(1f)) {
                    val functional = ((letters[0].length - letters[2].length) / 2f).coerceAtLeast(1f)
                    FunctionalKey(functional, KeyboardIconsSet.NAME_SHIFT_KEY)
                    letters[2].forEachIndexed { i, c -> LetterKey(c, letterHint(2, i)) }
                    FunctionalKey(functional, KeyboardIconsSet.NAME_DELETE_KEY)
                }
                Row(Modifier.weight(1f)) {
                    ModelKey(1.5f, ColorType.FUNCTIONAL_KEY_BACKGROUND, functionalShape) {
                        Text("?123", color = colors.color(ColorType.FUNCTIONAL_KEY_TEXT), fontSize = letterSize * 0.65f, maxLines = 1)
                    }
                    ModelKey(1f, ColorType.FUNCTIONAL_KEY_BACKGROUND, functionalShape) {
                        Text(",", color = colors.color(ColorType.FUNCTIONAL_KEY_TEXT), fontSize = letterSize, lineHeight = letterSize)
                        if (look.hints && !look.emojiKey)
                            Box(Modifier.align(Alignment.TopEnd).padding(top = 5.dp * zoom, end = 7.dp * zoom)) {
                                ModelIcon(ToolbarKey.EMOJI.name, colors.color(ColorType.KEY_HINT_TEXT), 11.dp * zoom)
                            }
                    }
                    if (hasLanguageKey) FunctionalKey(1f, KeyboardIconsSet.NAME_LANGUAGE_SWITCH_KEY)
                    if (look.emojiKey) FunctionalKey(1f, ToolbarKey.EMOJI.name)
                    ModelKey(5f - (if (hasLanguageKey) 1 else 0) - (if (look.emojiKey) 1 else 0),
                        ColorType.SPACE_BAR_BACKGROUND, functionalShape, alwaysVisible = true)
                    LetterKey('.', background = ColorType.FUNCTIONAL_KEY_BACKGROUND)
                    ModelKey(1.5f, ColorType.ACTION_KEY_BACKGROUND, actionShape, alwaysVisible = true) {
                        ModelIcon(KeyboardIconsSet.NAME_ENTER_KEY, colors.color(ColorType.ACTION_KEY_ICON), iconSize)
                    }
                }
            }
        }
    }
}

/** The strip above the keys: suggestions with the pinned keys, or the toolbar. */
@Composable
private fun Strip(look: Look, language: String, colors: Colors, height: Dp, zoom: Float, toolbarOpen: Boolean) {
    val mode = Settings.readToolbarMode(LocalContext.current.prefs())
    if (mode == ToolbarMode.HIDDEN) return
    val isOpen = mode == ToolbarMode.TOOLBAR_KEYS || toolbarOpen && mode == ToolbarMode.EXPANDABLE
    val tint = colors.color(ColorType.TOOL_BAR_KEY)
    val iconSize = 22.dp * zoom
    Row(Modifier.fillMaxWidth().height(height), verticalAlignment = Alignment.CenterVertically) {
        if (mode == ToolbarMode.EXPANDABLE)
            Box(
                Modifier.padding(4.dp * zoom).size(height - 8.dp * zoom).clip(CircleShape)
                    .background(colors.color(ColorType.TOOL_BAR_EXPAND_KEY_BACKGROUND)),
                contentAlignment = Alignment.Center
            ) {
                Box(Modifier.rotate(if (isOpen) 180f else 0f)) {
                    ModelIcon(KeyboardIconsSet.NAME_TOOLBAR_KEY, tint, iconSize)
                }
            }
        if (isOpen) {
            // few keys fill the strip and many can be scrolled, like on the keyboard
            val scroll = if (look.toolbar.size > 8) Modifier.horizontalScroll(rememberScrollState()) else Modifier
            Row(Modifier.weight(1f).then(scroll)) {
                look.toolbar.forEach {
                    Box(if (look.toolbar.size > 8) Modifier.width(44.dp * zoom) else Modifier.weight(1f), Alignment.Center) {
                        ModelIcon(it.name, tint, iconSize)
                    }
                }
            }
        } else {
            wordsFor(language).forEach {
                Text(it, Modifier.weight(1f), color = colors.color(ColorType.SUGGESTED_WORD), maxLines = 1,
                    style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
            }
            look.pinned.forEach {
                Box(Modifier.width(44.dp * zoom), Alignment.Center) { ModelIcon(it.name, tint, iconSize) }
            }
        }
    }
}

@Composable
private fun ModelIcon(name: String, tint: Color, size: Dp) {
    val id = KeyboardIconsSet.instance.iconIds[name.lowercase()] ?: return
    Icon(painterResourceCompat(id), null, Modifier.size(size), tint)
}

private fun Colors.color(type: ColorType) = Color(get(type))

private const val DIGITS = "1234567890"

private val languageHints = mapOf(
    "ru" to mapOf('е' to 'ё', 'х' to 'ъ', 'ы' to 'і', 'э' to 'є', 'и' to 'і', 'ь' to 'ъ'),
    "uk" to mapOf('г' to 'ґ', 'є' to '\'', 'и' to 'і')
)

/** like in symbols.txt */
private val SYMBOLS = listOf("%\\|=[]<>{}", "@#$\u005F&-+()/", "*\"':;!?")

private fun lettersFor(language: String) = when (language) {
    "ru" -> listOf("йцукенгшщзх", "фывапролджэ", "ячсмитьбю")
    "uk" -> listOf("йцукенгшщзхї", "фівапролджє", "ґячсмитьбю")
    else -> listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")
}

private fun wordsFor(language: String) = when (language) {
    "ru" -> listOf("да", "привет", "спасибо")
    "uk" -> listOf("так", "привіт", "дякую")
    else -> listOf("yes", "hello", "thanks")
}
