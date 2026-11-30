# Hybrid Keyboard — English (Gboard-style) + Bangla (Bangla Board layout)

A real Android input method (system keyboard). Offline, **no permissions**, no internet, no analytics.
Java + Android `InputMethodService`, Gradle. minSdk 24 (Android 7+), targetSdk 34.

## Get the APK (no coding, no Android Studio)

The APK is built automatically by GitHub Actions:

1. Create a free account at github.com and press **New repository** (name e.g. `HybridKeyboard`, Public or Private).
2. Press **uploading an existing file**, drag in **everything inside this folder**
   (keep the `.github` folder — it contains the build recipe; if your browser hides dot-folders, use
   GitHub Desktop or `git push` instead). Press **Commit changes**.
3. Open the **Actions** tab → the *Build HybridKeyboard APK* run starts by itself (about 5–8 minutes).
   If it does not start, press *Run workflow*.
4. When it is green, open the **Releases** page (right side of the repo home page) → download **HybridKeyboard.apk**
   (it is also available as an artifact on the finished Actions run).
5. Copy the APK to the phone, tap it, allow "install unknown apps" for your file manager/browser, install.

## Enable on the phone (Redmi / HyperOS)

1. Open the **Hybrid Keyboard** app → press **1. Enable keyboard** → switch *Hybrid Keyboard* on.
2. Press **2. Select as current keyboard** → choose *Hybrid Keyboard*.
3. Tap any text box. Globe key = English ⇄ বাংলা. Long-press globe/space = Android keyboard picker.

## What is inside

* **English**: QWERTY, Shift / double-tap Caps Lock, auto-capitalisation, `?123` symbols (2 pages) and numpad,
  long-press accents/digits/punctuation, word suggestions, auto-correct (backspace undoes it), double-space full stop,
  ~120k word offline dictionary (hunspell en_US), learns your own words locally (never in password fields).
* **Bangla**: the key arrangement of the reference *Bangla Board* APK, read from its own keyboard XML
  (3 character groups, 4-dot key cycles them in the same bottom-row position, ref / ya-phala / ra-phala / hasanta keys,
  all conjunct keys, vowel block in **light blue** instead of yellow), Bengali digits page, Bangla suggestions,
  conjunct-aware backspace. Output is plain Unicode.
* **Emoji**: ~1,900 emoji, categories, recents, offline search (English keywords and Bengali names).
* Settings screen: vibration, sound, suggestions, autocorrect, autocap, key height.

## Rebuild locally

`./gradlew assembleRelease` → `app/build/outputs/apk/release/HybridKeyboard.apk`
Logic tests: see `.github/workflows/build-apk.yml` (javac + `tests/CoreTest.java`).

## Signing

`keystore/hybridkeyboard.jks` (password `hybridkeyboard`) is a personal, project-local key so every build has the same
signature and updates install over older versions. Do not use it for Play Store publishing.

## Regenerating data

`tools/gen_bangla.py` (layouts from the reference APK), `tools/build_en.py`, `tools/build_emoji.py`.
