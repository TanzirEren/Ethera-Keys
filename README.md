# Ethera Keys

A GBoard-style Android keyboard, written in pure Java with zero third-party dependencies.

## Build
1. Open this folder in **Android Studio** (Koala or newer) and let Gradle sync
   (it downloads Gradle 8.7 automatically; JDK 17 from Android Studio is fine).
2. Run on a device / emulator (minSdk 26, Android 8.0+).
3. Open the app, tap **Enable Ethera Keys**, then **Switch to Ethera**.

## Structure (package `com.ethera.keys`)
| File | Role |
|---|---|
| `EtheraIME` | Input method service: typing logic, suggestions strip, panels, notes mode, clipboard capture |
| `KeyboardCanvasView` | Canvas keyboard: themes, key preview, long-press, glide trail, space swipe, repeat |
| `Layouts` | English, Banglish, Bangla (2 pages), Arabic, symbols, numeric layouts |
| `SuggestionEngine` | Completion, next word, auto-correct, glide matching, language-style learning |
| `BanglaPhonetic` | Banglish to Bangla script transliteration |
| `SensitiveFilter` | Privacy Shield (adult terms are never stored) |
| `Panels`, `EmojiData` | Emoji, clipboard, notes, phrases, text tools, quick settings |
| `KeyboardTheme`, `AppTheme` | 12 keyboard themes + custom, 10 app themes |
| `*Activity` | Main, Settings, Theme studio, Notes, Clipboard, Phrases, Insights, Voice |

Dictionaries live in `app/src/main/assets/dict/` (one word per line, most frequent first;
`bl.txt` is `banglish bangla`). Add words freely.
