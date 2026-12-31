#!/usr/bin/env bash
set -euo pipefail

# ERtiga OS Offline APK Builder
# Compiles pure Kotlin + Android Framework SDK into a signed, zipaligned Android 10 APK
# without requiring internet access or Gradle downloads.

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
APP_DIR="$ROOT_DIR/app/src/main"
BUILD_DIR="$ROOT_DIR/build_offline"
DIST_DIR="$ROOT_DIR/dist"

ANDROID_SDK="${ANDROID_HOME:-/opt/android-sdk}"
BUILD_TOOLS="$ANDROID_SDK/build-tools/35.0.0"
PLATFORM_JAR="$ANDROID_SDK/platforms/android-34/android.jar"
GRADLE_LIB="/usr/share/gradle-8.8/lib"
KOTLIN_STDLIB="$GRADLE_LIB/kotlin-stdlib-1.9.22.jar"

OUT_APK="$DIST_DIR/ErtigaOS-v3.1.0-liquid-glass-pro.apk"
KEYSTORE="$ROOT_DIR/keystore/ertigaos-debug.jks"

rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR/compiled_res" "$BUILD_DIR/gen" "$BUILD_DIR/classes" "$BUILD_DIR/dex" "$DIST_DIR" "$ROOT_DIR/keystore"

echo "[1/7] Compiling Android resources with aapt2..."
"$BUILD_TOOLS/aapt2" compile \
  --dir "$APP_DIR/res" \
  -o "$BUILD_DIR/res.zip"

echo "[2/7] Linking resources & generating R.java..."
ASSETS_FLAG=()
if [ -d "$APP_DIR/assets" ] && [ "$(ls -A "$APP_DIR/assets" 2>/dev/null)" ]; then
  ASSETS_FLAG=(-A "$APP_DIR/assets" -0 .png -0 .wav -0 .jpg)
  echo "      Bundling offline HD wallpapers, stereo WAV audio & city DB from $APP_DIR/assets"
fi

"$BUILD_TOOLS/aapt2" link \
  -I "$PLATFORM_JAR" \
  --manifest "$APP_DIR/AndroidManifest.xml" \
  --java "$BUILD_DIR/gen" \
  --auto-add-overlay \
  "${ASSETS_FLAG[@]}" \
  -o "$BUILD_DIR/unaligned.apk" \
  "$BUILD_DIR/res.zip"

echo "[3/7] Compiling generated R.java with javac..."
javac -source 11 -target 11 \
  -cp "$PLATFORM_JAR" \
  -d "$BUILD_DIR/classes" \
  $(find "$BUILD_DIR/gen" -name "*.java")

echo "[4/7] Compiling Kotlin sources with kotlinc 1.9.22..."
KT_FILES=$(find "$APP_DIR/java" -name "*.kt" | sort)
java -cp "$GRADLE_LIB/*:$GRADLE_LIB/plugins/*" \
  org.jetbrains.kotlin.cli.jvm.K2JVMCompiler \
  -no-stdlib \
  -jvm-target 11 \
  -cp "$PLATFORM_JAR:$KOTLIN_STDLIB:$BUILD_DIR/classes" \
  -d "$BUILD_DIR/classes" \
  $KT_FILES

echo "[5/7] Converting bytecode + kotlin-stdlib to classes.dex with d8 (min-api 24)..."
"$BUILD_TOOLS/d8" \
  --min-api 24 \
  --lib "$PLATFORM_JAR" \
  --output "$BUILD_DIR/dex" \
  $(find "$BUILD_DIR/classes" -name "*.class") \
  "$KOTLIN_STDLIB"

echo "[6/7] Packaging classes.dex & zipaligning..."
(cd "$BUILD_DIR/dex" && zip -q -u "$BUILD_DIR/unaligned.apk" classes*.dex)
"$BUILD_TOOLS/zipalign" -f -p 4 "$BUILD_DIR/unaligned.apk" "$BUILD_DIR/aligned.apk"

echo "[7/7] Signing APK with apksigner..."
if [ ! -f "$KEYSTORE" ]; then
  keytool -genkeypair -v \
    -keystore "$KEYSTORE" \
    -storepass ertigaos123 \
    -keypass ertigaos123 \
    -alias ertigaos \
    -keyalg RSA \
    -keysize 2048 \
    -validity 10000 \
    -dname "CN=ERtiga OS,OU=HeadUnit,O=ErtigaOS,L=India,C=IN" >/dev/null 2>&1
fi

"$BUILD_TOOLS/apksigner" sign \
  --min-sdk-version 21 \
  --v1-signing-enabled true \
  --v2-signing-enabled true \
  --v3-signing-enabled true \
  --ks "$KEYSTORE" \
  --ks-pass pass:ertigaos123 \
  --ks-key-alias ertigaos \
  --key-pass pass:ertigaos123 \
  --out "$OUT_APK" \
  "$BUILD_DIR/aligned.apk"

echo "Verifying APK signature (v1 + v2 + v3)..."
"$BUILD_TOOLS/apksigner" verify --min-sdk-version 21 --verbose "$OUT_APK" | head -n 10
ls -lh "$OUT_APK"
echo "DONE: $OUT_APK"
