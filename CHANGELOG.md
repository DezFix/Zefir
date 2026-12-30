# Changelog

**English** · [Русский](CHANGELOG.ru.md)

The format is [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), versions follow [SemVer](https://semver.org/).

## [1.6.1] - 2026-12-30

### Changed
- **Glide typing is ready at once after switching the language.** The words of the last languages stay in memory instead of being read from the dictionary every time.
- Words are found by the trace of the finger faster, with the same results.

## [1.6.0] - 2026-12-29

### Added
- **The keyboard floats by itself where it is needed.** In RustDesk, AnyDesk, TeamViewer and other remote desktops it no longer covers half of the screen. In other apps it stays as usual.
- **Every app remembers your choice.** The button behind the arrow on the strip takes the keyboard off the bottom of the screen or puts it back, and the next time it opens the same way in that app.
- **A bar to handle the floating keyboard.**
  - Move it by any part of the bar below the keys.
  - The drop on the bar makes it see-through, the corner changes the size.
  - To put it back, press the arrow on the bar or pull the keyboard over the bottom of the screen.
  - Portrait and landscape have their own size and place.

### Changed
- The floating keyboard has rounded corners and a frame, and is larger at first.

### Fixed
- Near the edge of the screen the floating keyboard could react to touches in another place than it was drawn.
- Rarely the keyboard could start without suggestions, because the folder of the dictionary was created twice at the same time.

## [1.5.1] - 2026-12-29

### Fixed
- **A dark window with corrections no longer covers the keyboard.** Android opened it on a tap on a word with a mistake, in the colors of the app, so it could be unreadable. The word is still underlined in red. On Android 12 and newer the window can be brought back in "Text correction" → "Show spellchecker suggestions".

## [1.5.0] - 2026-12-28

### Added
- **Symbols on the letters.** The keys show which symbol a long press types: @, #, -, (, ! and others. The Ukrainian letters on the Russian layout stay where they were.
- **"Check for updates" in the settings.** It opens the page with the newest version in the browser. When the version is more than a month old, the line moves up and is highlighted. The keyboard still has no internet permission, so it does not check by itself.

### Changed
- A long press on the comma opens emoji, and the key shows it. The clipboard is next to it.
- The page with symbols has no key with arrows. To move the cursor, slide over the space bar. The key can be brought back in "All settings" → "Preferences".

## [1.4.0] - 2026-12-27

### Added
- **Graffit theme and key style**, close to the look of Gboard: light and dark colors, slightly rounded keys and a pill-shaped enter key. The colors are in "Keyboard look" → "Themes", the key style is in "Appearance" → "Style". Made by [@4aba](https://github.com/4aba) in [#1](https://github.com/DezFix/Zefir/pull/1), thank you!

## [1.3.0] - 2026-12-27

### Added
- **Links and numbers from a copied text.** Copy a long message, and the link, phone, card number or IBAN in it can be pasted separately, above the keys or in the clipboard history. Numbers are pasted without spaces.

### Changed
- The clipboard has two buttons instead of eleven: clear and close. The others can be brought back in the settings of the toolbar.
- On the Ukrainian layout a long press on **є** types the apostrophe. The letter with a stress mark is next to it.

## [1.2.0] - 2026-12-26

### Added
- **Themes with pictures.** Nine landscapes, twelve gradients, twelve new colors and your own photo, which can be darkened and moved. "Keyboard look" → "Themes" shows them on the model first.
- **Screenshots in the clipboard.** A new screenshot appears in the clipboard history and above the keys, one tap puts it into a chat. It is off until you turn it on, because it needs access to photos.

### Fixed
- The right key is typed when the finger slips a little during a tap. Before, such a tap typed the next key or was taken for gesture typing.
- A short slip on the space bar or on delete no longer moves the cursor or selects text instead of pressing the key.

## [1.1.0] - 2026-12-26

### Added
- **The look is set up on a model.** Height, number row, gap, letter size, buttons and colors change on a model of the keyboard at once. The keyboard itself changes after "Apply".

### Changed
- Six buttons behind the arrow instead of nine. Redo, select word and the cursor arrows can be brought back in "Keyboard look" → "Buttons".
- The main settings screen is shorter: rare sections are under "All settings".

### Fixed
- Gesture typing no longer loses the first letter when the phone lags at the start of a word.

## [1.0.0] - 2026-12-26

The first version, based on HeliBoard 4.2.

### Added
- **Voice typing without the internet.** TinyASR writes in the language of the current layout. English, Russian and Ukrainian are built in, models for other languages are added from a file.
- **Open glide typing.** Works without a closed library.
- **Ukrainian dictionary**, and an English layout next to a non-Latin system language.
- **Ukrainian letters on the Russian layout** with a long press: і, ї, є, ґ.

### Changed
- **New look.** Flat round keys, pill-shaped space bar and function keys, colors of the wallpaper on Android 12 and newer, the microphone on the suggestion strip.
- **Backups are off.** Android does not copy the data of the keyboard to the cloud.

### Fixed
- Opening the settings of a fresh install no longer deletes the dictionary the keyboard is using.

### Removed
- Reading contacts, collecting glide data and loading native libraries from files.
