#!/usr/bin/env bash
# Herramientas: JDK 17, Android SDK 35 y Android Build Tools 35.
# La clave privada no forma parte de este proyecto.
set -euo pipefail
cd "$(dirname "$0")"
SDKROOT="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
: "${SDKROOT:?Configura ANDROID_SDK_ROOT}"
: "${CHACHI_KEYSTORE:?Indica la ruta al almacén de firma}"
: "${CHACHI_SIGN_PASSWORD:?Carga la contraseña de firma de forma protegida}"
export CHACHI_SIGN_PASSWORD
BT="${CHACHI_BUILD_TOOLS:-$SDKROOT/build-tools/35.0.0}"
PLATFORM="$SDKROOT/platforms/android-35/android.jar"
BUILD="${CHACHI_BUILD_DIR:-$PWD/build}"
mkdir -p "$BUILD"
BUILD="$(cd "$BUILD" && pwd)"
rm -rf "$BUILD/classes" "$BUILD/dex"
mkdir -p "$BUILD/classes" "$BUILD/dex"
find src -name '*.java' -print0 | xargs -0 javac -encoding UTF-8 -source 8 -target 8 -classpath "$PLATFORM" -d "$BUILD/classes"
jar cf "$BUILD/classes.jar" -C "$BUILD/classes" .
"$BT/d8" --min-api 33 --lib "$PLATFORM" --output "$BUILD/dex" "$BUILD/classes.jar"
"$BT/aapt" package -f -M AndroidManifest.xml -I "$PLATFORM" -F "$BUILD/unsigned.apk"
(cd "$BUILD/dex" && zip -q -j "$BUILD/unsigned.apk" classes.dex)
"$BT/zipalign" -f 4 "$BUILD/unsigned.apk" "$BUILD/aligned.apk"
"$BT/apksigner" sign --ks "$CHACHI_KEYSTORE" --ks-key-alias chachi --ks-pass env:CHACHI_SIGN_PASSWORD --key-pass env:CHACHI_SIGN_PASSWORD --out "$BUILD/CHACHI-0.2.1-prueba.apk" "$BUILD/aligned.apk"
"$BT/apksigner" verify --verbose "$BUILD/CHACHI-0.2.1-prueba.apk"
"$BT/zipalign" -c 4 "$BUILD/CHACHI-0.2.1-prueba.apk"
"$BT/aapt" dump badging "$BUILD/CHACHI-0.2.1-prueba.apk" | grep -E '^package:|^sdkVersion:|^targetSdkVersion:|^uses-permission:|^launchable-activity:'
sha256sum "$BUILD/CHACHI-0.2.1-prueba.apk"
