#!/usr/bin/env bash
# Static regression checks for the released local-only build. Does not capture network traffic.
set -euo pipefail
cd "$(dirname "$0")/.."
: "${ANDROID_SDK_ROOT:?Configura ANDROID_SDK_ROOT}"
BT="${CHACHI_BUILD_TOOLS:-$ANDROID_SDK_ROOT/build-tools/35.0.0}"
APK="${1:?Indica la ruta absoluta del APK}"
python3 - "$BT" "$APK" <<'PY'
from pathlib import Path
from tempfile import TemporaryDirectory
from zipfile import ZipFile
from xml.etree import ElementTree as ET
import re,subprocess,sys
bt, apk = Path(sys.argv[1]), Path(sys.argv[2])
ns='{http://schemas.android.com/apk/res/android}'
manifest=ET.parse('AndroidManifest.xml').getroot()
assert not any(x.get(ns+'name')=='android.permission.INTERNET' for x in manifest if x.tag.startswith('uses-permission'))
print('1. Manifiesto fuente sin permiso INTERNET.')
perms=subprocess.check_output([bt/'aapt','dump','permissions',apk],text=True)
assert 'android.permission.INTERNET' not in perms
print('2. Manifiesto del APK firmado sin permiso INTERNET.')
base=Path('src/app/chachi/companero')
source='\n'.join(p.read_text() for p in base.glob('*.java'))
blocked=re.compile(r'https?://|URLConnection|\b(?:Socket|HttpClient|OkHttpClient|WebView|DownloadManager)\b|Intent\.ACTION_(?:SEND|VIEW|WEB_SEARCH)')
assert not blocked.search(source) and not (base/'Remote.java').exists()
print('3. Sin cliente remoto, URLs de servicio ni delegación web en el código de la app.')
with ZipFile(apk) as z, TemporaryDirectory() as tmp:
    dexes=[n for n in z.namelist() if re.fullmatch(r'classes\d*\.dex',n)]
    assert dexes==['classes.dex'] and all('/lib/' not in '/'+n for n in z.namelist())
    p=Path(tmp)/'classes.dex'; p.write_bytes(z.read('classes.dex'))
    dex=p.read_bytes()
    assert not re.search(rb'Ljava/net/(?:URL|[A-Za-z]*Socket|HttpURLConnection);|Ljavax/net/|Landroid/webkit/WebView;|Lokhttp|https?://|Lapp/chachi/companero/Remote;',dex)
print('4. DEX entregado sin referencias a los transportes o proveedores examinados.')
voice=(base/'Voice.java').read_text()
assert 'createOnDeviceSpeechRecognizer' in voice and '.createSpeechRecognizer(' not in voice and 'if(!airplane()||!speakReady||tts==null)' in voice
assert 'if(!airplane()){state.accept(' in voice and voice.count('boolean safe=airplane()')==1
print('5. Entrada y salida de voz sujetas a la comprobación local de modo avión en el código.')
PY
