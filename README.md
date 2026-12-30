# Gemini Chat — Android app

A simple AI chat app for Adeel's Samsung Galaxy A56 (Android 17).
Type a question, Gemini answers. It also has quick-tap prompt buttons
grouped by category (Everyday, Health, Money, Work, Pakistan / travel,
Learning / ideas) — tap one, edit the `[placeholder]` if there is one,
then press Send.

**Model:** `gemini-2.5-flash` — Google's stable Flash model, called via the
Gemini API at `generativelanguage.googleapis.com`.
Change it in one place if you ever need to: `MODEL` in `MainActivity.kt`
(and in `gemini-chat-web.html`).

**Your API key is never in this project.** There is no key hard-coded
anywhere. You paste your own key in the app, it is stored only on the
phone (Android: SharedPreferences; web version: the browser's local
storage), and it is sent only to Google's Gemini API.

## Option 1 — Install the APK (easiest)

File: **`GeminiChat-debug.apk`** (in this folder, 681 KB, version 1.0)

1. Copy the APK to your A56 — for example send it to yourself, or
   copy it over USB.
2. On the phone, tap the APK file to install it. The first time, Android
   will ask you to allow installing from that source (e.g. Files or
   Chrome) — allow it just for this install.
3. Open **Gemini Chat**.

This is a debug-signed APK, built from the source in this folder and
verified with `apksigner verify`. It is not from the Play Store, so
Android will warn you — that is normal for an app installed this way.

## Option 2 — Use the web version right away (no install)

File: **`gemini-chat-web.html`** — open it in Chrome on your phone.
It does the same thing (chat, prompt buttons, typing indicator,
saved chat) and stores your key only in that browser on that phone.
You can add it to your home screen from Chrome's menu if you like.

## Get a free Gemini API key

1. On your phone or computer, go to **https://aistudio.google.com**
2. Sign in with your Google account.
3. Tap **Get API key** (or "Create API key") and copy the key.
4. In the app, tap **API key** at the top (the panel also opens
   automatically the first time you open the app), paste the key,
   and tap **Save key**.

The free tier is enough for everyday chatting. If Google ever says the
free tier is used up, wait a while or check your usage in AI Studio.

## If something goes wrong

- **"Please add your Gemini API key first"** — no key saved yet. See above.
- **"That API key didn't work (error 400 / 403)"** — the key was typed
  or pasted wrong, or it was deleted in AI Studio. Re-enter it, or make
  a new one.
- **"No internet connection"** — check Wi-Fi or mobile data and try again.
- **"Gemini took too long to reply"** — just try again.

## Build it yourself

### In Android Studio (normal way)
1. Open this folder as a project in Android Studio.
2. Let it download the Android Gradle Plugin / Kotlin plugin and sync.
3. Run on your phone, or **Build → Build App Bundle(s) / APK(s) →
   Build APK(s)**.

Project: package `com.adeel.geminichat`, compileSdk 34, minSdk 26,
targetSdk 34. It uses no third-party libraries — only the Android
framework (`HttpURLConnection`, `org.json`, `SharedPreferences`) — so
the build is small and fast.

### From the command line (no Android Studio)
`./build-apk.sh` — builds the same APK using the SDK command-line
tools and the Kotlin compiler directly. It needs:
- JDK 17 (`JAVA_HOME`)
- Android SDK with platform 34 and build-tools 34.0.0 (`ANDROID_SDK`
  or `~/android-tools/Android/Sdk`)
- Kotlin compiler (`KOTLINC` or `~/android-tools/kotlinc/bin/kotlinc`)

Output: `build-manual/GeminiChat-debug.apk` (also copied to the
project root as `GeminiChat-debug.apk`).

Note: a normal Gradle build (`./gradlew assembleDebug`) was attempted
on the machine that built this APK, but Gradle's build daemon kept
dying on that VM, so the APK was built with the SDK tools directly
instead. The Gradle files are still included and work normally in
Android Studio.

## Files

| File | What it is |
|---|---|
| `GeminiChat-debug.apk` | Ready-to-install app (debug-signed) |
| `gemini-chat-web.html` | Same chat app as a web page — no install needed |
| `app/src/main/java/com/adeel/geminichat/MainActivity.kt` | The whole app: chat, prompts, API calls, key storage |
| `app/src/main/res/layout/activity_main.xml` | The chat screen layout |
| `app/build.gradle.kts`, `build.gradle.kts`, `settings.gradle.kts` | Gradle build files (Android Studio) |
| `build-apk.sh` | Command-line build script (no Gradle needed) |
| `README.md` | This file |
