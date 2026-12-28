// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.common

object Links {
    const val DICTIONARY_URL = "https://codeberg.org/Helium314/aosp-dictionaries"
    const val DICTIONARY_DOWNLOAD_SUFFIX = "/raw/branch/main/"
    const val DICTIONARY_NORMAL_SUFFIX = "dictionaries/"
    const val DICTIONARY_EMOJI_CLDR_SUFFIX = "emoji_cldr_signal_dictionaries/"
    const val GITHUB = "https://github.com/DezFix/Zefir"
    const val LATEST_RELEASE = "$GITHUB/releases/latest"
    const val LICENSE = "$GITHUB/blob/main/LICENSE"
    const val DOCUMENTATION = "$GITHUB#documentation"
    const val VOICE_MODELS = "https://github.com/dkaraush/tinyasr/tree/main/models"
    /** the keyboard this one is based on, its layouts and themes work here, too */
    const val HELIBOARD = "https://github.com/HeliBorg/HeliBoard"
    private const val WIKI_URL = "$HELIBOARD/wiki"
    const val LAYOUT_WIKI_URL = "$WIKI_URL/2.-Layouts"
    const val CUSTOM_LAYOUTS = "$HELIBOARD/discussions/categories/custom-layout"
    const val CUSTOM_COLORS = "$HELIBOARD/discussions/categories/custom-colors"
}

val combiningRange = 0x300..0x35b
