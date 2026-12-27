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
s='\n'.join(p.read_text() for p in src.glob('*.java') if p.name not in {'GroqProvider.java','OpenRouterProvider.java','OnlineCall.java'})
assert not re.search(r'https?://|URLConnection|\b(?:Socket|HttpClient|OkHttpClient|WebView|DownloadManager)\b|Intent\.ACTION_(?:SEND|VIEW|WEB_SEARCH)',s)
assert '.createSpeechRecognizer(' not in s and 'createOnDeviceSpeechRecognizer(' in s
assert not (src/'Remote.java').exists()
a=(src/'SpeechInput.java').read_text();b=(src/'Voice.java').read_text()
assert 'if(!offline.getAsBoolean())' in a and 'Por privacidad, activa el modo avión' in a
assert 'if(onlyVosk){selectVosk(j);return;}' in a and '!onlyVosk&&!avoidAndroid&&androidAvailable()' in a
provider=(src/'GroqProvider.java').read_text()
assert provider.count('https://')==1 and 'https://api.groq.com/openai/v1/chat/completions' in provider and 'setInstanceFollowRedirects(false)' in provider
assert not re.search(r'Reminders|AgendaText|SpeechInput|ChatLine|AudioRecord|LocalTts',provider)
backup=(src/'OpenRouterProvider.java').read_text()
assert backup.count('https://')==1 and 'https://openrouter.ai/api/v1/chat/completions' in backup and 'openrouter/free' in backup and 'setInstanceFollowRedirects(false)' in backup
assert not re.search(r'Reminders|AgendaText|SpeechInput|ChatLine|AudioRecord|LocalTts',backup)
online=(src/'OnlineAssistant.java').read_text(); main=(src/'MainActivity.java').read_text()
assert 'ChachiController.decide' in main and 'Autorizar consulta' in main and 'AgendaText.overlapsPrivate(inputText,saved)' in main
assert 'allowed.contains(id)' in online and 'ProviderChain.complete(approved,options' in online
assert 'onlineVosk' in b and 'this::airplane' in b
assert not re.search(r'Reminders|AgendaText|ChatLine',online)
manifest=Path('AndroidManifest.xml').read_text()
assert '<activity android:name=".OnlineActivity" android:exported="false"' in manifest
t=(src/'LocalTts.java').read_text()
assert 'this::airplane' in b and 'if(!isolated.getAsBoolean())' in t and '.isNetworkConnectionRequired()' in t
assert t.index('Voice chosen=tts.getVoice()')<t.index('tts.speak(r.text')
assert all(k in t for k in ['onStart(String id)','onDone(String id)','onError(String id,int code)','onStop(String id'])
assert 'android:configChanges="orientation|screenSize|screenLayout|keyboardHidden"' in Path('AndroidManifest.xml').read_text()
assert 'Usa el desbloqueo del HONOR' not in s and 'lock.isDeviceSecure()' in s
assert a.index('mic.stop();}')<a.index('cue(j.flow);')<a.index('if(android)startAndroid(j);')<a.index('if(!j.flow.afterCue())')<a.index('mic.read(samples')
assert 'closePfd(out)' in a and 'mic.release()' in a and 'vosk.close()' in a and 'model.close()' in a
print('Fuente: sin STT genérico; ruta privada conserva aislamiento; ruta IA solo Vosk y envío explícito a proveedores autorizados, sin acceso a historia o agenda; TTS detrás de modo avión.')
PY
