#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_SDK_ROOT:?Configura Android SDK 35}"
: "${CHACHI_KEYSTORE:?Usa el almacén original de CHACHI}"
: "${CHACHI_SIGN_PASSWORD:?Configura la contraseña por el entorno, no en las fuentes}"
export CHACHI_SIGN_PASSWORD
EXPECTED_CERT=874de47959b7dc9003e13c55db6a24f93e1d1b6d90033d810e311673b7268bfe
actual=$(keytool -exportcert -alias chachi -keystore "$CHACHI_KEYSTORE" -storepass:env CHACHI_SIGN_PASSWORD | sha256sum | cut -d" " -f1)
[[ "$actual" == "$EXPECTED_CERT" ]] || { echo "La firma no es la de CHACHI 0.2.2; se detuvo la compilación." >&2; exit 1; }
BT="${CHACHI_BUILD_TOOLS:-$ANDROID_SDK_ROOT/build-tools/35.0.0}"
PLATFORM="$ANDROID_SDK_ROOT/platforms/android-35/android.jar"
OUT="${CHACHI_BUILD_DIR:-$PWD/build}"; mkdir -p "$OUT"; OUT="$(cd "$OUT" && pwd)"
DEPS="${CHACHI_DEPS:-$OUT/deps}"; mkdir -p "$DEPS"; DEPS="$(cd "$DEPS" && pwd)"
while read -r name hash url; do
  if [[ ! -f "$DEPS/$name" ]]; then curl -fsSL --retry 2 "$url" -o "$DEPS/$name.tmp"; mv "$DEPS/$name.tmp" "$DEPS/$name"; fi
  printf '%s  %s\n' "$hash" "$DEPS/$name" | sha256sum -c -
done < dependencies.tsv
python3 tests/verify-voice-apk.py "$DEPS"
W=$(mktemp -d "$OUT/work.XXXXXX"); trap 'rm -rf "$W"' EXIT
mkdir "$W/classes" "$W/dex" "$W/tests"
V=vosk-android-0.3.75.aar; J=jna-5.18.1.aar
unzip -p "$DEPS/$V" classes.jar > "$W/vosk.jar"
unzip -p "$DEPS/$J" classes.jar > "$W/jna.jar"
javac --release 11 -encoding UTF-8 -d "$W/tests" src/app/chachi/companero/ModelFiles.java tests/app/chachi/companero/ModelFilesTest.java
java -cp "$W/tests" app.chachi.companero.ModelFilesTest "$DEPS/vosk-model-small-es-0.42.zip"
bash tests/test-voice-flow.sh
javac --release 11 -encoding UTF-8 -classpath "$PLATFORM:$W/vosk.jar:$W/jna.jar" -d "$W/classes" src/app/chachi/companero/*.java
jar cf "$W/app.jar" -C "$W/classes" .
cp "$W/app.jar" "$OUT/classes.jar"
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
APK="$OUT/CHACHI-0.3.0-prueba.apk"
"$BT/apksigner" sign --ks "$CHACHI_KEYSTORE" --ks-key-alias chachi --ks-pass env:CHACHI_SIGN_PASSWORD --v4-signing-enabled false --out "$APK" "$W/aligned.apk"
"$BT/apksigner" verify --verbose --print-certs "$APK" | tee "$OUT/signature.txt"
grep -Fq "Signer #1 certificate SHA-256 digest: $EXPECTED_CERT" "$OUT/signature.txt"
"$BT/zipalign" -c -P 16 4 "$APK"
python3 tests/verify-voice-apk.py "$DEPS" --apk "$APK" --aapt "$BT/aapt"
wc -c "$APK"; sha256sum "$APK"
