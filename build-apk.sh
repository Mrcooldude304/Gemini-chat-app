#!/bin/bash
# Manual APK build for Gemini Chat — no Gradle needed.
# Uses the Android SDK command-line tools + the Kotlin compiler.
# Run from the project root:  ./build-apk.sh
set -e
cd "$(dirname "$0")"

SDK="${ANDROID_SDK:-$HOME/android-tools/Android/Sdk}"
JAVA_HOME="${JAVA_HOME:-$HOME/android-tools/jdk-17.0.21.1+2}"
KOTLINC="${KOTLINC:-$HOME/android-tools/kotlinc/bin/kotlinc}"
BT="$SDK/build-tools/34.0.0"
PLATFORM="$SDK/platforms/android-34/android.jar"
APP=app/src/main
OUT=build-manual

export PATH="$JAVA_HOME/bin:$PATH"
rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex"

echo "== 1. Compile resources =="
"$BT/aapt2" compile --dir "$APP/res" -o "$OUT/compiled.zip"

echo "== 2. Link resources (generates R.java) =="
"$BT/aapt2" link -o "$OUT/base.apk" \
  --manifest "$APP/AndroidManifest.xml" \
  -I "$PLATFORM" \
  --java "$OUT/gen" \
  --version-code 1 --version-name 1.0 \
  "$OUT/compiled.zip"

echo "== 3. Compile Kotlin =="
"$KOTLINC" "$APP/java/com/adeel/geminichat/MainActivity.kt" "$OUT/gen/com/adeel/geminichat/R.java" \
  -cp "$PLATFORM" -d "$OUT/classes"

echo "== 4. DEX =="
(cd "$OUT/classes" && jar cf ../classes.jar .)
"$BT/d8" --lib "$PLATFORM" --output "$OUT/dex" \
  "$OUT/classes.jar" "$HOME/android-tools/kotlinc/lib/kotlin-stdlib.jar"

echo "== 5. Add dex to APK =="
cp "$OUT/base.apk" "$OUT/app-debug.apk"
(cd "$OUT/dex" && zip -q ../app-debug.apk classes.dex)

echo "== 6. Align + sign =="
"$BT/zipalign" -f 4 "$OUT/app-debug.apk" "$OUT/app-debug-aligned.apk"
if [ ! -f "$OUT/debug.keystore" ]; then
  keytool -genkeypair -keystore "$OUT/debug.keystore" -storepass android \
    -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Android Debug,O=Android,C=US" >/dev/null 2>&1
fi
"$BT/apksigner" sign --ks "$OUT/debug.keystore" --ks-pass pass:android \
  --key-pass pass:android --out "$OUT/GeminiChat-debug.apk" "$OUT/app-debug-aligned.apk"

echo "== 7. Verify =="
"$BT/apksigner" verify "$OUT/GeminiChat-debug.apk"
"$BT/aapt2" dump badging "$OUT/GeminiChat-debug.apk" | head -5
ls -lh "$OUT/GeminiChat-debug.apk"
echo "BUILD OK: $OUT/GeminiChat-debug.apk"
