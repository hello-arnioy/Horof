# Horof Keyboard

Horof is a standalone Android keyboard with phonetic Bangla, Probhat, National (Jatiya), Bangla letters, and English QWERTY. Typing stays on the device.

## Install and try

1. Open the debug APK on a phone running Android 8.0 or later. If Android prompts you, allow APK installation from the app you used to open the file.
2. Open **Horof Keyboard** and tap **Enable in Android Settings**. Turn on **Horof Keyboard** in Android’s keyboard settings.
3. Return to Horof, tap **Select Horof**, and choose it in the Android picker.
4. In the practice field, choose **Phonetic** from the keyboard icon and type `ami banglay likhi` using the on-screen keys. It becomes **আমি বাংলায় লিখি** as you type. Tap a suggestion to accept it and add a space.

Open **Horof Keyboard → Spacebar swipe layouts** to choose which layouts are included, then tap **Save**. All layouts are included by default. Clear every checkbox to turn off layout switching by swipe. Swipe left on the spacebar for the next selected layout or right for the previous one. Tap it to insert a space. The keyboard icon at the top left lets you pick a layout directly. Horof remembers your selection. Hold the icon to open Android’s keyboard picker. In the direct Bangla layout, tap **◌া** to get vowel signs, **্**, and Bangla digits. Tap **123** for symbols or the smile icon for emoji.

On **Probhat · প্রভাত** and **National · জাতীয়**, tap **Shift** for the shifted keys or **আরও** for extra characters. To type a conjunct, enter a consonant, **্** (হসন্ত), and the next consonant. In Probhat, the হসন্ত is at the slash position. In National, it is at the G position. The National extras include standalone vowels such as **আ**, **ই**, and **উ**.

The on-screen layouts use the base and Shift positions of [XKB Probhat](https://sources.debian.org/src/xkeyboard-config/2.29-2/symbols/in/#L2484) and [XKB Bangladesh National](https://cgit.freedesktop.org/xkeyboard-config/tree/symbols/bd?id=96534c209cbc9676172e35407102d7abd6746d9b). National uses the classic BDS 1738:2004 mapping. Horof groups additional characters on the **আরও** panel.

The phonetic engine uses a small built-in dictionary plus transliteration rules for other words.

## Build

Use JDK 17 or newer and Android SDK Platform 36 with Build Tools 35.0.0. Point `JAVA_HOME` and `ANDROID_SDK_ROOT` at those installations, then run:

```sh
./build.sh
```

The script produces and verifies `build/horof-debug.apk`. It creates a test signing key under `build/` on the first run.

The interface uses [Google Material Symbols Outlined](https://developers.google.com/fonts/docs/material_symbols) under the [Apache 2.0 license](src/main/res/raw/material_symbols_license.txt).
