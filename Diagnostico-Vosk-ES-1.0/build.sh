#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_SDK_ROOT:?Configura Android SDK 35}"
: "${DIAG_KEYSTORE:?Usa un almacén independiente de CHACHI}"
: "${DIAG_SIGN_PASSWORD:?Configura la contraseña por el entorno, no en las fuentes}"
export DIAG_SIGN_PASSWORD
BT="${DIAG_BUILD_TOOLS:-$ANDROID_SDK_ROOT/build-tools/35.0.0}"
PLATFORM="$ANDROID_SDK_ROOT/platforms/android-35/android.jar"
OUT="${DIAG_OUT:-$PWD/build}"; mkdir -p "$OUT"; OUT="$(cd "$OUT" && pwd)"
DEPS="${DIAG_DEPS:-$OUT/deps}"; mkdir -p "$DEPS"; DEPS="$(cd "$DEPS" && pwd)"
while read -r name hash url; do
  if [[ ! -f "$DEPS/$name" ]]; then curl -fsSL --retry 2 "$url" -o "$DEPS/$name.tmp"; mv "$DEPS/$name.tmp" "$DEPS/$name"; fi
  printf '%s  %s\n' "$hash" "$DEPS/$name" | sha256sum -c -
done < dependencies.tsv
python3 tests/verify-package.py "$DEPS"
W=$(mktemp -d "$OUT/work.XXXXXX"); trap 'rm -rf "$W"' EXIT
mkdir "$W/classes" "$W/dex" "$W/tests"
V=vosk-android-0.3.75.aar; J=jna-5.18.1.aar
unzip -p "$DEPS/$V" classes.jar > "$W/vosk.jar"
unzip -p "$DEPS/$J" classes.jar > "$W/jna.jar"
javac --release 11 -encoding UTF-8 -d "$W/tests" src/app/chachi/voskdiag/ModelFiles.java tests/ModelFilesTest.java
java -cp "$W/tests" app.chachi.voskdiag.ModelFilesTest "$DEPS/vosk-model-small-es-0.42.zip"
javac --release 11 -encoding UTF-8 -classpath "$PLATFORM:$W/vosk.jar:$W/jna.jar" -d "$W/classes" src/app/chachi/voskdiag/*.java
jar cf "$W/app.jar" -C "$W/classes" .
"$BT/d8" --min-api 33 --lib "$PLATFORM" --output "$W/dex" "$W/app.jar" "$W/vosk.jar" "$W/jna.jar"
"$BT/aapt" package -f -M AndroidManifest.xml -I "$PLATFORM" -F "$W/unsigned.apk"
python3 - "$W" "$DEPS" <<'PY'
from pathlib import Path
import sys,zipfile
w,d=map(Path,sys.argv[1:]);abi='arm64-v8a'
with zipfile.ZipFile(w/'unsigned.apk','a') as apk:
 for dex in sorted((w/'dex').glob('classes*.dex')):apk.write(dex,dex.name,compress_type=zipfile.ZIP_DEFLATED)
 for aar,lib in [('vosk-android-0.3.75.aar','libvosk.so'),('jna-5.18.1.aar','libjnidispatch.so')]:
  with zipfile.ZipFile(d/aar) as libzip:apk.writestr(f'lib/{abi}/{lib}',libzip.read(f'jni/{abi}/{lib}'),compress_type=zipfile.ZIP_STORED)
 name='vosk-model-small-es-0.42.zip';apk.write(d/name,'assets/'+name,compress_type=zipfile.ZIP_STORED)
 for notice in sorted(Path('licenses').glob('*.txt')):apk.write(notice,'assets/licenses/'+notice.name,compress_type=zipfile.ZIP_DEFLATED)
PY
"$BT/zipalign" -f -P 16 4 "$W/unsigned.apk" "$W/aligned.apk"
APK="$OUT/Diagnostico-Vosk-ES-1.0-prueba.apk"
"$BT/apksigner" sign --ks "$DIAG_KEYSTORE" --ks-key-alias voskdiag --ks-pass env:DIAG_SIGN_PASSWORD --v4-signing-enabled false --out "$APK" "$W/aligned.apk"
"$BT/apksigner" verify --verbose --print-certs "$APK"
"$BT/zipalign" -c -P 16 4 "$APK"
python3 tests/verify-package.py "$DEPS" --apk "$APK" --aapt "$BT/aapt"
wc -c "$APK"; sha256sum "$APK"
