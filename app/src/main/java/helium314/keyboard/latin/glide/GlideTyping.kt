// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.glide

import helium314.keyboard.keyboard.Keyboard
import helium314.keyboard.latin.SuggestedWords.SuggestedWordInfo
import helium314.keyboard.latin.common.InputPointers
import helium314.keyboard.latin.dictionary.Dictionary
import helium314.keyboard.latin.utils.Log
import java.util.Locale
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/** Glide typing for the dictionaries of one language: reads the words in background and finds them by the trace. */
internal class GlideTyping(private val locale: Locale) {
    private class Prepared(val dictionary: Dictionary, val lexicon: GlideLexicon)

    @Volatile private var main: Prepared? = null
    @Volatile private var personal: GlideLexicon? = null
    private var personalTime = 0L
    private var pending: Future<*>? = null

    /** Starts reading the words if it is necessary. Cheap, can be called often. */
    @Synchronized
    fun prepare(keys: GlideKeys, mainDictionary: Dictionary?, personalDictionaries: List<Dictionary>) {
        if (keys.count() < MIN_LETTERS) return
        var isMainReady = mainDictionary == null
                || main?.let { it.dictionary === mainDictionary && it.lexicon.fits(keys) } == true
        if (!isMainReady) {
            // the language was used before, its words are still in memory
            mainDictionary!!.contentId?.let { cache.get(it, locale, keys) }?.let {
                main = Prepared(mainDictionary, it)
                isMainReady = true
            }
        }
        if (pending?.isDone == false) return
        val isPersonalReady = personal?.fits(keys) == true && System.nanoTime() - personalTime < PERSONAL_MAX_AGE_NS
        if (isMainReady && isPersonalReady) return
        pending = worker.submit {
            if (!isPersonalReady) {
                personal = readPersonal(keys, personalDictionaries)
                personalTime = System.nanoTime()
            }
            if (!isMainReady) {
                val lexicon = readMain(keys, mainDictionary!!)
                // no words from a closed dictionary: try again with the next one
                main = lexicon?.let { Prepared(mainDictionary, it) }
            }
        }
    }

    private fun readMain(keys: GlideKeys, dictionary: Dictionary): GlideLexicon? {
        val start = System.nanoTime()
        val builder = GlideLexicon.Builder(keys, locale)
        // frequency 0 marks words that should not be suggested
        val isComplete = dictionary.visitWords { word, frequency -> if (frequency > 0) builder.add(word, frequency) }
        if (!isComplete) return null
        return builder.build().also {
            dictionary.contentId?.let { id -> cache.put(id, locale, it) }
            Log.i(TAG, "$locale: ${it.size()} words in ${(System.nanoTime() - start) / 1_000_000} ms")
        }
    }

    private fun readPersonal(keys: GlideKeys, dictionaries: List<Dictionary>): GlideLexicon {
        val builder = GlideLexicon.Builder(keys, locale)
        for (dictionary in dictionaries) {
            val isHistory = dictionary.mDictType == Dictionary.TYPE_USER_HISTORY
            dictionary.visitWords { word, frequency ->
                // the history also has typos that were typed only once
                if (!isHistory || frequency >= MIN_HISTORY_FREQUENCY)
                    builder.add(word, frequency.coerceIn(1, MAX_PERSONAL_FREQUENCY))
            }
        }
        return builder.build()
    }

    /** @param mayWait if the finger is lifted and the words are still being read, it's better to wait than to lose the word */
    fun getSuggestions(
        keys: GlideKeys, pointers: InputPointers, weight: Float, dictionary: Dictionary, mayWait: Boolean
    ): List<SuggestedWordInfo> {
        if (mayWait && main?.lexicon?.fits(keys) != true) waitForWords()
        val lexicons = listOfNotNull(main?.lexicon, personal).filter { it.fits(keys) }
        if (lexicons.isEmpty()) return emptyList()
        return GlideDecoder(keys)
            .decode(pointers.xCoordinates, pointers.yCoordinates, pointers.pointerSize, lexicons, MAX_RESULTS)
            .map {
                SuggestedWordInfo(it.word, "", toDictionaryScore(it.score, weight), SuggestedWordInfo.KIND_CORRECTION,
                    dictionary, SuggestedWordInfo.NOT_AN_INDEX, SuggestedWordInfo.NOT_A_CONFIDENCE)
            }
    }

    private fun waitForWords() {
        val task = synchronized(this) { pending } ?: return
        try {
            task.get(MAX_WAIT_MS, TimeUnit.MILLISECONDS)
        } catch (_: TimeoutException) {
            Log.w(TAG, "$locale: words are not ready")
        } catch (e: ExecutionException) {
            Log.e(TAG, "$locale: can't read words", e)
        }
    }

    companion object {
        private const val TAG = "GlideTyping"
        private const val MIN_LETTERS = 10
        private const val MAX_RESULTS = 18
        private const val MAX_WAIT_MS = 4000L
        private const val PERSONAL_MAX_AGE_NS = 30_000_000_000L
        private const val MIN_HISTORY_FREQUENCY = 120
        private const val MAX_PERSONAL_FREQUENCY = 140

        // Switching the language creates everything anew, and reading of the words takes seconds on a slow phone.
        private val cache = GlideCache(3 * GlideLexicon.MAX_WORDS)

        private val worker = Executors.newSingleThreadExecutor {
            Thread(it, "glide-words").apply {
                priority = Thread.MIN_PRIORITY
                isDaemon = true
            }
        }

        // The rest of the code expects scores in the range of the native decoder.
        internal fun toDictionaryScore(score: Float, weight: Float) =
            ((2_000_000 + score * 70_000) * weight).toInt().coerceAtLeast(1)

        fun keysOf(keyboard: Keyboard): GlideKeys {
            val letters = LinkedHashMap<Char, Pair<Int, Int>>()
            for (key in keyboard.sortedKeys) {
                if (key.code !in 1..0xffff || !Character.isLetter(key.code)) continue
                val letter = key.code.toChar().lowercaseChar()
                if (letter !in letters) letters[letter] = key.x + key.width / 2 to key.y + key.height / 2
            }
            return GlideKeys(letters.keys.toCharArray(), letters.values.map { it.first }.toIntArray(),
                letters.values.map { it.second }.toIntArray(), keyboard.mMostCommonKeyWidth, keyboard.mMostCommonKeyHeight)
        }
    }
}
