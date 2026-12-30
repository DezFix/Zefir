# How it works

**English** · [Русский](ARCHITECTURE.ru.md)

Zefir is [HeliBoard](https://github.com/HeliBorg/HeliBoard) 4.2 with voice typing, open glide typing and stricter privacy. The package of the code is still `helium314.keyboard`, so that fixes from HeliBoard are easy to carry over.

## Voice typing

The code is in `latin/voice`, the bridge to the native library in `app/src/main/jni/voice`.

1. `VoiceInput` reacts to the microphone key and finds a model for the language of the layout.
2. `VoiceSession` records 16 kHz sound and hands it to TinyASR on a separate thread. Silero VAD finds where speech starts and ends.
3. `VoiceTranscript` turns events into text: spaces, a small letter in the middle of a sentence.
4. Text that may still change is shown as text being typed, the final one is inserted.

Dictation stops after 10 seconds of silence, or as soon as you type. The model leaves the memory 2 minutes later. Models lie in the APK uncompressed and are mapped into memory from it, so they take no extra space.

## Glide typing

The code is in `latin/glide`. HeliBoard needs a closed library from Google for this, Zefir has its own decoder.

1. `GlideLexicon` reads words from the dictionary of the language and keeps the path of each over the keys. For huge dictionaries only the 300,000 most common words are kept. `GlideCache` holds the words of the last languages, so switching back does not read them again.
2. `GlideDecoder` compares the trace of the finger with the paths of words that start and end near it.
3. The closeness of the shape and the frequency of the word give the order of suggestions.

On synthetic traces with a noise of about a fifth of a key, the right word was first in 93% of cases and among the first three in 99%, for Russian and for English. Real fingers are less accurate.

## Other changes from HeliBoard

- Removed: reading contacts, collecting glide data, loading a native library from a file, handing voice over to another keyboard.
- Added: Ukrainian dictionary, an English layout next to a non-Latin system language.
- Other defaults: rounded keys with borders, dynamic colors, vibration, popup of the pressed key, globe key.
