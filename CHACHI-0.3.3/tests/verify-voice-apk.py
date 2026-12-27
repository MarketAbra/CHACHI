#!/usr/bin/env python3
"""Inspect the pinned ELF inputs and the actual packaged Android binaries."""
import argparse, hashlib, io, pathlib, re, struct, subprocess, zipfile
p=argparse.ArgumentParser();p.add_argument('deps',type=pathlib.Path);p.add_argument('--apk',type=pathlib.Path);p.add_argument('--aapt');a=p.parse_args()
libs={}
for pattern,name in [('vosk-android-0.3.75.aar','libvosk.so'),('jna-5.18.1.aar','libjnidispatch.so')]:
    with zipfile.ZipFile(a.deps/pattern) as z:
        assert b'android.permission.INTERNET' not in z.read('AndroidManifest.xml')
        b=z.read('jni/arm64-v8a/'+name);libs['lib/arm64-v8a/'+name]=b
        assert b[:6]==b'\x7fELF\x02\x01' and struct.unpack_from('<H',b,18)[0]==183
        offset=struct.unpack_from('<Q',b,32)[0];stride,count=struct.unpack_from('<HH',b,54)
        loads=[]
        for i in range(count):
            t,_,o,v,_,_,_,align=struct.unpack_from('<IIQQQQQQ',b,offset+i*stride)
            if t==1: loads.append(align);assert align>=16384 and (o-v)%16384==0,(name,align)
        assert loads
        print(f'{name}: ELF64 AArch64, {len(loads)} PT_LOAD alineados a 16 KB')
model='vosk-model-small-es-0.42.zip'
raw=(a.deps/model).read_bytes()
assert hashlib.sha256(raw).hexdigest()=='09b239888f633ef2f0b4e09736e3d9936acfd810bc65d53fad45261762c6511f'
with zipfile.ZipFile(io.BytesIO(raw)) as model_z:
    assert len([i for i in model_z.infolist() if not i.is_dir()])==14
    assert sum(i.file_size for i in model_z.infolist())==60_286_598 and model_z.testzip() is None
if a.apk:
    info=subprocess.check_output([a.aapt,'dump','badging',str(a.apk)],text=True)
    assert "package: name='app.chachi.companero' versionCode='8' versionName='0.3.3-prueba'" in info
    assert "sdkVersion:'33'" in info and "targetSdkVersion:'35'" in info
    assert "native-code: 'arm64-v8a'" in info
    assert re.findall(r"^uses-permission(?:-sdk-\d+)?: name='([^']+)'",info,re.M)==['android.permission.INTERNET','android.permission.ACCESS_NETWORK_STATE','android.permission.ACCESS_WIFI_STATE','android.permission.RECORD_AUDIO','android.permission.POST_NOTIFICATIONS','android.permission.RECEIVE_BOOT_COMPLETED','android.permission.SCHEDULE_EXACT_ALARM']
    xml=subprocess.check_output([a.aapt,'dump','xmltree',str(a.apk),'AndroidManifest.xml'],text=True)
    for attr in ('allowBackup','usesCleartextTraffic','extractNativeLibs'):
        assert re.search(attr+r'\([^)]*\)=\(type 0x12\)0x0\b',xml),(attr,xml)
    with zipfile.ZipFile(a.apk) as z,a.apk.open('rb') as f:
        assert set(n for n in z.namelist() if n.startswith('lib/'))==set(libs)
        for n,data in libs.items():
            zi=z.getinfo(n);assert zi.compress_type==zipfile.ZIP_STORED and z.read(n)==data
            f.seek(zi.header_offset+26);nlen,xlen=struct.unpack('<HH',f.read(4))
            assert (zi.header_offset+30+nlen+xlen)%16384==0
        assert z.read('assets/'+model)==raw
        for n in [n for n in z.namelist() if re.fullmatch(r'classes\d*\.dex',n)]:
            d=z.read(n)
            for bad in (b'createSpeechRecognizer',b'Landroid/provider/MediaStore;',b'Lokhttp3/',b'firebase',b'supabase'):
                assert bad not in d,bad
    print('APK: paquete original, permisos originales más INTERNET optativo, dos ELF ARM64 sin comprimir alineados, modelo intacto y sin referencias al reconocedor general.')
print('Modelo: ZIP íntegro, huella fijada, 14 archivos y 60.286.598 bytes extraíbles.')
