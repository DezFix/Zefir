// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.glide

import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertSame

class GlideCacheTest {
    private fun keys(letters: String) =
        GlideKeys(letters.toCharArray(), IntArray(letters.length) { it * 100 }, IntArray(letters.length), 100, 100)

    private val keys = keys("abcdefgh")

    private fun lexicon(vararg words: String) =
        GlideLexicon.Builder(keys, Locale.ENGLISH).apply { words.forEach { add(it, 100) } }.build()

    @Test fun findsOnlyTheSameWords() {
        val cache = GlideCache(10)
        val lexicon = lexicon("bad", "bed")
        cache.put("a", Locale.ENGLISH, lexicon)
        assertSame(lexicon, cache.get("a", Locale.ENGLISH, keys))
        assertNull(cache.get("b", Locale.ENGLISH, keys)) // the dictionary was replaced
        assertNull(cache.get("a", Locale.FRENCH, keys))
        assertNull(cache.get("a", Locale.ENGLISH, keys("abcdefg"))) // another layout
    }

    @Test fun forgetsTheOldest() {
        val cache = GlideCache(4)
        val first = lexicon("bad", "bed")
        val second = lexicon("bag", "beg")
        val third = lexicon("cab", "dab")
        cache.put("1", Locale.ENGLISH, first)
        cache.put("2", Locale.ENGLISH, second)
        cache.get("1", Locale.ENGLISH, keys) // now the second one is the oldest
        cache.put("3", Locale.ENGLISH, third)
        assertSame(first, cache.get("1", Locale.ENGLISH, keys))
        assertNull(cache.get("2", Locale.ENGLISH, keys))
        assertSame(third, cache.get("3", Locale.ENGLISH, keys))
    }

    @Test fun emptyDoesNotReplaceWords() {
        val cache = GlideCache(2)
        val words = lexicon("bad", "bed")
        val empty = lexicon()
        cache.put("words", Locale.ENGLISH, words)
        cache.put("empty", Locale.ENGLISH, empty)
        assertSame(words, cache.get("words", Locale.ENGLISH, keys))
        assertSame(empty, cache.get("empty", Locale.ENGLISH, keys))
    }
}
