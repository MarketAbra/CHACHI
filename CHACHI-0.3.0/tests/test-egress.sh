#!/usr/bin/env bash
# Static checks only. No traffic capture is implied.
set -euo pipefail
cd "$(dirname "$0")/.."
: "${ANDROID_SDK_ROOT:?}" "${CHACHI_DEPS:?}"
BT="${CHACHI_BUILD_TOOLS:-$ANDROID_SDK_ROOT/build-tools/35.0.0}"
APK="${1:?APK absoluta}"
python3 tests/verify-voice-apk.py "$CHACHI_DEPS" --apk "$APK" --aapt "$BT/aapt"
python3 - <<'PY'
from pathlib import Path
import re
src=Path('src/app/chachi/companero')
s='\n'.join(p.read_text() for p in src.glob('*.java'))
assert not re.search(r'https?://|URLConnection|\b(?:Socket|HttpClient|OkHttpClient|WebView|DownloadManager)\b|Intent\.ACTION_(?:SEND|VIEW|WEB_SEARCH)',s)
assert '.createSpeechRecognizer(' not in s and 'createOnDeviceSpeechRecognizer(' in s
assert not (src/'Remote.java').exists()
a=(src/'SpeechInput.java').read_text();b=(src/'Voice.java').read_text()
assert 'if(!offline.getAsBoolean())' in a and 'Por privacidad, activa el modo avión' in a
assert 'if(!airplane()||!speakReady||tts==null)' in b
assert a.index('mic.stop();}')<a.index('cue(j.flow);')<a.index('if(android)startAndroid(j);')<a.index('if(!j.flow.afterCue())')<a.index('mic.read(samples')
assert 'closePfd(out)' in a and 'mic.release()' in a and 'vosk.close()' in a and 'model.close()' in a
print('Fuente: sin ruta remota/genérica; red bloqueada durante escucha; orden de señal y captura y cierre comprobados estáticamente.')
PY
