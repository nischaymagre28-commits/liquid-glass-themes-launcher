#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="/home/antigravity/LiquidGlassLauncher"
APP_MAIN="$PROJECT_DIR/app/src/main"
BUILD_DIR="$PROJECT_DIR/build"
SDK="/opt/android-sdk"
BT="$SDK/build-tools/35.0.0"
PLATFORM="$SDK/platforms/android-35/android.jar"
OUT_APK="$PROJECT_DIR/LiquidGlassLauncher-v1.0.0-universal.apk"
KEYSTORE="$PROJECT_DIR/release-key.jks"

echo "=== Cleaning build directory ==="
rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR/compiled_res" "$BUILD_DIR/gen" "$BUILD_DIR/classes" "$BUILD_DIR/dex"

echo "=== [1/6] Compiling resources with aapt2 ==="
"$BT/aapt2" compile --dir "$APP_MAIN/res" -o "$BUILD_DIR/compiled_res.zip"

echo "=== [2/6] Linking APK and generating R.java ==="
"$BT/aapt2" link \
    --proto-format \
    -o "$BUILD_DIR/base-proto.apk" \
    -I "$PLATFORM" \
    --manifest "$APP_MAIN/AndroidManifest.xml" \
    --java "$BUILD_DIR/gen" \
    --auto-add-overlay \
    "$BUILD_DIR/compiled_res.zip" 2>/dev/null || true

"$BT/aapt2" link \
    -o "$BUILD_DIR/unsigned.apk" \
    -I "$PLATFORM" \
    --manifest "$APP_MAIN/AndroidManifest.xml" \
    --java "$BUILD_DIR/gen" \
    --auto-add-overlay \
    "$BUILD_DIR/compiled_res.zip"

echo "=== [3/6] Compiling Java sources (Java 8 bytecode for API 21-36 compatibility) ==="
JAVA_FILES=$(find "$APP_MAIN/java" "$BUILD_DIR/gen" -name "*.java" | sort)
javac --release 8 -Xlint:deprecation -encoding UTF-8 -cp "$PLATFORM" -d "$BUILD_DIR/classes" $JAVA_FILES

echo "=== [4/6] Converting bytecode to DEX with d8 (min-api 21) ==="
CLASS_FILES=$(find "$BUILD_DIR/classes" -name "*.class" | sort)
"$BT/d8" --min-api 21 --lib "$PLATFORM" --output "$BUILD_DIR/dex" $CLASS_FILES

echo "=== [5/6] Packaging classes.dex and aligning APK ==="
cp "$BUILD_DIR/unsigned.apk" "$BUILD_DIR/with_dex.apk"
(cd "$BUILD_DIR/dex" && zip -q -u "$BUILD_DIR/with_dex.apk" classes*.dex)
"$BT/zipalign" -f -p 4 "$BUILD_DIR/with_dex.apk" "$BUILD_DIR/aligned.apk"

echo "=== [6/6] Signing APK (v1 + v2 + v3 schemes for Android 5.0 - 16!) ==="
STORE_PASS="${KEYSTORE_PASS:-android}"
ALIAS_PASS="${KEY_PASS:-$STORE_PASS}"
if [ ! -f "$KEYSTORE" ]; then
    keytool -genkeypair -v \
        -keystore "$KEYSTORE" \
        -alias liquidglass \
        -keyalg RSA -keysize 2048 -validity 10000 \
        -storepass "$STORE_PASS" -keypass "$ALIAS_PASS" \
        -dname "CN=Liquid Glass Launcher, OU=Themes, O=LiquidGlass, L=Mumbai, S=MH, C=IN" >/dev/null 2>&1
fi

"$BT/apksigner" sign \
    --ks "$KEYSTORE" \
    --ks-key-alias liquidglass \
    --ks-pass "pass:$STORE_PASS" \
    --key-pass "pass:$ALIAS_PASS" \
    --v1-signing-enabled true \
    --v2-signing-enabled true \
    --v3-signing-enabled true \
    --out "$OUT_APK" \
    "$BUILD_DIR/aligned.apk"

echo "=== SUCCESS! Built: $OUT_APK ==="
ls -lh "$OUT_APK"
