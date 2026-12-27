#!/usr/bin/env bash
# Compila la APK de instrumentación (no se entrega al teléfono).
set -euo pipefail
cd "$(dirname "$0")/../.."
: "${ANDROID_SDK_ROOT:?}" "${CHACHI_KEYSTORE:?}" "${CHACHI_SIGN_PASSWORD:?}" "${CHACHI_BUILD_DIR:?}"
export CHACHI_SIGN_PASSWORD
BT="${CHACHI_BUILD_TOOLS:-$ANDROID_SDK_ROOT/build-tools/35.0.0}";
SDK="$ANDROID_SDK_ROOT/platforms/android-35/android.jar"; OUT="$CHACHI_BUILD_DIR/emulator-tests"
mkdir -p "$OUT/classes" "$OUT/dex"
javac -encoding UTF-8 -source 8 -target 8 -classpath "$SDK:$CHACHI_BUILD_DIR/classes.jar" -d "$OUT/classes" tests/emulator/src/app/chachi/companero/Smoke.java
jar cf "$OUT/test.jar" -C "$OUT/classes" .
"$BT/d8" --min-api 33 --lib "$SDK" --classpath "$CHACHI_BUILD_DIR/classes.jar" --output "$OUT/dex" "$OUT/test.jar"
"$BT/aapt" package -f -M tests/emulator/AndroidManifest.xml -I "$SDK" -F "$OUT/unsigned.apk"
(cd "$OUT/dex" && zip -q -j "$OUT/unsigned.apk" classes.dex)
"$BT/zipalign" -f 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"
"$BT/apksigner" sign --ks "$CHACHI_KEYSTORE" --ks-key-alias chachi --ks-pass env:CHACHI_SIGN_PASSWORD --key-pass env:CHACHI_SIGN_PASSWORD --out "$OUT/CHACHI-tests.apk" "$OUT/aligned.apk"
