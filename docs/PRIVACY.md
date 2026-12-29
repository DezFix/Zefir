# Privacy

**English** · [Русский](PRIVACY.ru.md)

A keyboard sees everything you type: messages, passwords, card numbers. Zefir is built so that you do not have to trust promises.

## Nothing leaves the phone

The app does not ask for the `INTERNET` permission. Without it Android does not let an app open a network connection. There are no analytics, no ads and no accounts.

Links in the settings, such as the page with voice models, open in your browser. The browser goes online, not the keyboard.

## Permissions

| Permission | What for |
|---|---|
| Microphone | Voice typing. Asked for when you press the microphone for the first time |
| Photos | Only for screenshots in the clipboard, which is off by default. Asked for when you turn it on. The keyboard asks Android only for new files from the screenshots folder |
| Vibration | Response to a key press |
| Start after a reboot | Restores the languages of the keyboard after an update or a restart |
| User dictionary | Reads and adds words in Android's own dictionary |

HeliBoard can also read contacts to suggest names. In Zefir this is removed.

## What is stored on the phone

| What | How to turn it off or delete |
|---|---|
| Words you type often, for better suggestions | **Text correction**, or incognito mode |
| Clipboard history, 10 minutes by default | **Preferences**, or delete entries in the clipboard itself |
| Copies of new screenshots, if you turned it on. Deleted together with the clipboard history | **Preferences** → **Screenshots in the clipboard** |
| Photos you chose as a theme | **Keyboard look** → **Themes** |
| Settings (including the apps where you turned the floating keyboard on or off), your layouts, dictionaries and voice models | Clear the data of the app |

- **Voice.** The sound is kept only in memory while it is being recognized, and is never written to a file.
- **Backups.** Android does not copy the data of the keyboard to the cloud or to a new phone. You can save the settings to a file yourself in **Advanced**.

## How to check

1. Open the settings of the app in Android and look at all its permissions: there is no network access.
2. Or look into the APK: `aapt2 dump permissions Zefir-<version>-universal.apk`.
3. The build stops if an unexpected permission appears: see [`scripts/check-apk.sh`](../scripts/check-apk.sh).

## What the keyboard cannot protect from

The app you type in receives the text, and what it does with it depends on that app. The clipboard is shared by the whole phone.
