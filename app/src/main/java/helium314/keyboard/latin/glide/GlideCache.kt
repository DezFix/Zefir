// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.glide

import java.lang.ref.SoftReference
import java.util.Locale

/** Keeps the words of the last used languages, up to [maxWords] in total. The system may take the memory back at any time. */
internal class GlideCache(private val maxWords: Int) {
    private class Entry(val contentId: String, val locale: Locale, val size: Int, val lexicon: SoftReference<GlideLexicon>)

    private val entries = ArrayDeque<Entry>() // the last used first

    @Synchronized
    fun get(contentId: String, locale: Locale, keys: GlideKeys): GlideLexicon? {
        entries.removeAll { it.lexicon.get() == null }
        val entry = entries.firstOrNull {
            it.contentId == contentId && it.locale == locale && it.lexicon.get()?.fits(keys) == true
        } ?: return null
        entries.remove(entry)
        entries.addFirst(entry)
        return entry.lexicon.get()
    }

    @Synchronized
    fun put(contentId: String, locale: Locale, lexicon: GlideLexicon) {
        entries.addFirst(Entry(contentId, locale, lexicon.size(), SoftReference(lexicon)))
        while (entries.size > MAX_ENTRIES || entries.size > 1 && entries.sumOf { it.size } > maxWords) entries.removeLast()
    }

    private companion object {
        const val MAX_ENTRIES = 8 // a layout of another language gives an empty lexicon, it takes no memory but is still counted
    }
}
