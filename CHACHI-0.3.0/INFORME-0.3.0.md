# CHACHI 0.3.0 — Integración de reconocimiento local y señal de escucha

**Compilación firmada de prueba.** El usuario probó la app independiente Diagnóstico Vosk ES en el Samsung SM-A127M (Android 13, arm64-v8a y armeabi-v7a, páginas de 4 KB). Informó seis frases correctas en modo sin red, 1,73 s al iniciar, 0,17 s al finalizar, PSS observado de 134–141 MB, sin limitación térmica. Eso acredita el diagnóstico en el Samsung, no prueba el arranque, la actualización, el audio o el rendimiento de CHACHI 0.3.0. No se tocó el HONOR.

## Cambios

- `src/app/chachi/companero/Voice.java`: conserva TTS y su política de privacidad. La escucha se delega a `SpeechInput`.
- `SpeechInput.java`: consulta únicamente `createOnDeviceSpeechRecognizer` con soporte local `es-US`. Para esta ruta exige entrada PCM por pipe y una sesión segmentada (formatos añadidos en [RecognizerIntent, API 33](https://developer.android.com/reference/android/speech/RecognizerIntent)); no acepta un resultado genérico como respaldo. Si no hay soporte local comprobable, carga Vosk. Si el servicio Android falla después de la señal, no repite el pitido ni simula que entendió lo dicho: la siguiente pulsación de Hablar prueba Vosk. Si no hay motor, queda escritura.
- La sesión muestra «Preparando micrófono…». Se inicializa y comprueba el micrófono y se detiene, se reproduce un pitido suave de 116 ms sin reconocimiento activo, se espera la cola de sonido (140 ms) y se vuelve a abrir la captura. Ya activa la compuerta, se muestra «Te escucho…». Las muestras del pitido no se leen ni se pasan al motor en esta secuencia; su audibilidad, resonancia y latencia no se comprobaron en Android. Una sesión se corta a los 20 s de escucha; la preparación también tiene límite. La salida detiene la captura y cierra el motor/pipe. El volumen del pitido sigue el volumen multimedia del teléfono.
- `VoiceFlow.java` encapsula selección, preparación, señal única, captura, parada y cancelación. `ModelFiles.java` comprueba el ZIP, limita entradas y tamaño y extrae a un directorio privado de voz, separado de la agenda. No se guardan grabaciones ni transcripciones en disco; el texto reconocido se muestra en el chat efímero existente, que se borra al salir de la actividad.
- `AndroidManifest.xml`: versionCode 5, versión 0.3.0-prueba y bibliotecas nativas empaquetadas sin extracción por instalador. `build.sh`, `dependencies.tsv`, `licenses/` y `tests/`: dependencias fijadas, verificación, alineación y licencias. Vosk Android 0.3.75, JNA 5.18.1 y `vosk-model-small-es-0.42`; solo arm64-v8a. Vosk y modelo Apache 2.0; JNA bajo su opción Apache 2.0 con sus avisos y libffi. Se adjuntan avisos de componentes nativos identificados; completar procedencia exacta del precompilado antes de distribución pública de binarios.
- `MainActivity.java`, `Dialogue.java`, `Local.java`, `AgendaText.java`, `Reminders.java` y `Vault.java` conservan los bytes de 0.2.2. No hay migración ni cambios en conversación, confirmaciones, categorías, citas, alarmas o almacenamiento de agenda. Vosk solo transcribe. Se conserva la exigencia de modo avión con Wi-Fi apagado durante STT y TTS. Sin permiso `INTERNET`, reconocedor general ni APIs remotas.

## Resultados comprobados

| Prueba | Resultado |
|---|---|
| Lógica de 0.2.2 | 214 aprobadas (21 reglas, 103 diálogo, 90 agenda/fechas/cancelación) + 5 de arranque/regex en JVM |
| Compatibilidad de expresiones del host | 12 patrones en ICU4C y 8 casos aprobados; no prueba Android |
| Voz y modelo | 20 casos JVM de selector/compuerta/señal/parada/cancelación + 9 pruebas de extracción, integridad, cancelación y validación del modelo |
| Compilación y binario | APK firmada v3, ELF AArch64 y offsets APK a 16 KB, huellas de artefactos, manifiesto y DEX examinados; permisos originales sin INTERNET |
| Android | APK de instrumentación compilada, no ejecutada. No hay equipo conectado. Inicialización/liberación física de micrófono, sonido, selección real de servicio, actualización, datos y avisos pendientes de Samsung. |
| Base 0.2.2 | Se compararon sus 23 archivos con el ZIP entregado. APK original conserva SHA-256 `ce19aa78e61ebc0a3903edb41055d3fda8c1a8cc0abdfcccc4d40700497b076b`. |

## Archivo entregado

- `CHACHI-0.3.0-prueba.apk`, **50.218.408 bytes**, SHA-256 `5d0649c8d2c7cda20e26ff3bff1caa2b1461fb18f8fe81d0eb17a3218404e950`.
- `app.chachi.companero`, minSdk 33, targetSdk 35, versionCode **5** (0.2.2: **4**).
- Mismo certificado SHA-256 de CHACHI 0.2.2: `874de47959b7dc9003e13c55db6a24f93e1d1b6d90033d810e311673b7268bfe`.
