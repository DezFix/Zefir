<div align="center">

<img src="assets/zefir.svg" width="120" alt="Zefir logo">

# Zefir

**Android keyboard that keeps everything on the phone**

[![Release](https://img.shields.io/github/v/release/DezFix/Zefir?label=release&color=blue)](https://github.com/DezFix/Zefir/releases/latest)
[![License](https://img.shields.io/badge/license-GPL--3.0-blue)](LICENSE)
![Platform](https://img.shields.io/badge/platform-Android%205.0%2B-blue)

**English** · [Русский](README.ru.md)

[Download](https://github.com/DezFix/Zefir/releases/latest) · [Privacy](docs/PRIVACY.md) · [What's new](CHANGELOG.md) · [Report a bug](https://github.com/DezFix/Zefir/issues)

</div>

It looks and works like the keyboard you are used to, but it has no internet permission, so it cannot send what you type. Press the microphone and speak: the phone turns speech into text by itself, in the language of the current layout. Russian layout gives Russian text, English layout gives English.

![Zefir: accented letters on a long press, voice typing, dark theme](assets/screenshot.png)

## Features

- **Voice typing without the internet.** Speech is recognized by [TinyASR](https://github.com/dkaraush/tinyasr), an open neural network from Telegram. English, Russian and Ukrainian are built in, other languages are added from a file.
- **Glide typing.** Slide over the letters without lifting the finger. The decoder is open and written for Zefir, no closed library is needed.
- **No internet permission.** Android itself does not let the app go online. The build is checked for this automatically.
- **Ukrainian letters on the Russian layout.** Hold **ы** or **и** for **і** and **ї**, **э** or **е** for **є**, **г** for **ґ**.
- **Familiar look.** Soft round keys without clutter, colors of your wallpaper on Android 12 and newer, light and dark, the microphone on the suggestion strip.
- **Suggestions and autocorrection.** They work on the phone. Backspace right after a correction brings your word back.
- **Themes.** Landscapes, gradients, colors or your own photo behind the keys.
- **Screenshots in the clipboard.** A new screenshot is offered above the keys, if you turn it on.
- **Links and numbers from a copied text.** A link, phone, card number or IBAN is pasted without the rest of the message, numbers without spaces.
- **Floating keyboard.** In RustDesk and other remote desktops it comes off the bottom of the screen by itself, in other apps with one button, and every app remembers it. Move it, resize it, make it see-through.
- **Clipboard history, emoji, one-handed mode, number row.** Everything can be set up or turned off.
- **Your own layouts and themes.** Change any key, color or background picture.

![Keyboard look: size, buttons and themes on a model](assets/look.png)

![Themes: sea, city, sunset](assets/themes.png)

## Install

Download one of the files from [Releases](https://github.com/DezFix/Zefir/releases/latest):

| File | Who it is for |
|---|---|
| `Zefir-<version>-universal.apk` | Everyone: fits any phone, about 66 MB |
| `Zefir-<version>-arm64-v8a.apk` | Phones with a 64-bit ARM processor, that is most of the modern ones. 2 MB less |
| `Zefir-<version>-armeabi-v7a.apk` | Old phones with a 32-bit processor |
| `Zefir-<version>-x86_64.apk` | Emulators and Chromebooks |

Releases are built by GitHub Actions straight from this repository. Checksums are next to the files, in `SHA256SUMS.txt`. The app is not in Google Play, so Android will ask to allow installing from the browser or the file manager.

## Quick start

1. Open Zefir and follow the steps: turn the keyboard on, then choose it.
2. Add your languages in **Languages & Layouts**.
3. Press the microphone on the strip above the keys, allow access to it and speak.

| Action | How |
|---|---|
| Speak instead of typing | Microphone on the strip. Press again or type anything to stop |
| Type a Ukrainian letter | Hold **ы**, **и**, **э**, **е**, **х** or **г** on the Russian layout |
| Type a symbol | Hold the letter that shows it |
| Open emoji | Hold the comma |
| Change the language | Globe key, or hold the space bar |
| Make the keyboard float | Arrow on the strip, then the button with six dots |
| Move the cursor | Slide over the space bar |
| Delete several words | Slide left from the delete key |
| Change the height, number row, buttons and theme | Settings → **Keyboard look**. A model shows the changes first |
| Open the settings | Arrow on the strip, then the gear |

## Limitations

- **Voice typing makes mistakes.** By the [measurements of the TinyASR authors](https://github.com/dkaraush/tinyasr#readme), about 5–8 words out of 100 are wrong in Russian, 7–9 in Ukrainian and 8–14 in English. Noise and quiet speech make it worse.
- **One language at a time.** English words inside Russian speech are often written in Russian letters.
- **Glide typing is new.** It has been tested with synthetic traces and on an emulator, but not yet by many people on real phones. After a language is opened for the first time, it needs a moment to read the dictionary.
- **No sync and no updates by itself.** Without the internet the keyboard cannot check for a new version. **Check for updates** in the settings opens the page with the newest one, or let [Obtainium](https://github.com/ImranR98/Obtainium) follow the releases.
- **No GIF search, no translator.** They need the internet.

## Documentation

| Document | What it covers |
|---|---|
| [Privacy](docs/PRIVACY.md) | Permissions, what is stored on the phone and how to check it |
| [How it works](docs/ARCHITECTURE.md) | Voice typing, glide typing, changes from HeliBoard |
| [Development](docs/DEVELOPMENT.md) | Build, tests, releasing |
| [Layouts](docs/LAYOUTS.md) | File format for your own layouts |

## Build

You need JDK 17, the Android SDK with NDK 28 and [Rust](https://rustup.rs).

```bash
git clone https://github.com/DezFix/Zefir.git
cd Zefir
scripts/prepare-voice.sh
./gradlew assembleDebug
```

The result is in `app/build/outputs/apk/debug`.

## Support

Zefir is free and has no ads. If you find it useful, you can support it on [Ko-fi](https://ko-fi.com/dezfix).

## License

[GPL-3.0](LICENSE). Zefir is based on [HeliBoard](https://github.com/HeliBorg/HeliBoard) 4.2, which grew out of OpenBoard and the AOSP keyboard ([Apache-2.0](LICENSE-Apache-2.0)). Voice: [TinyASR](https://github.com/dkaraush/tinyasr) (GPL-3.0 or later) and [Silero VAD](https://github.com/snakers4/silero-vad) (MIT). Dictionaries: [AOSP dictionaries](https://codeberg.org/Helium314/aosp-dictionaries). Some icons are under [CC BY-SA 4.0](LICENSE-CC-BY-SA-4.0). Zefir is not connected with Google, Telegram or HeliBoard.
