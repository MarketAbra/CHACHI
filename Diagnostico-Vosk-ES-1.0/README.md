# Diagnóstico Vosk ES 1.0 — fuente de prueba independiente

Paquete `app.chachi.voskdiag`, versionCode 1, Android 13 o superior, variante única `arm64-v8a`. No depende de, actualiza ni accede a CHACHI (`app.chachi.companero`). No añade clientes de red, permisos de Internet, reconocedor del sistema o servicios remotos. Solo solicita `RECORD_AUDIO`. La captura es por botón, visible y acotada a 25 s; el audio no se guarda. El único archivo persistente del diagnóstico es el modelo extraído y su marca de verificación, en el espacio privado sin respaldo. No registra ni guarda el texto.

## Compilación cloud

SDK 35/Build Tools 35, JDK 17, Python 3, curl y unzip. `build.sh` obtiene y comprueba las tres descargas fijadas en `dependencies.tsv` (o reutiliza `DIAG_DEPS`), ejecuta pruebas de modelo en la JVM, compila con javac/D8, verifica las bibliotecas nativas y empaqueta y firma. Define `ANDROID_SDK_ROOT`, `DIAG_KEYSTORE` (PKCS12 con alias `voskdiag`, distinto de la firma de CHACHI) y `DIAG_SIGN_PASSWORD` mediante un entorno protegido. No se incluyen claves, contraseñas, binarios de dependencias ni el ZIP del modelo en este paquete de fuentes. El APK entregado sí trae el modelo.

## Verificación de esta entrega

- `Diagnostico-Vosk-ES-1.0-prueba.apk`, 50.185.644 bytes (≈47,86 MiB), SHA-256 `dcdb364fc6b2bbedb4a04a935c18bcbe6510653f32ec80a993b285f3c85013ad`.
- Firma v3 independiente, certificado SHA-256 `ac4270ec1575e79672e7cabcd80e9227d6d42985ac82e5ebb1651bbcf2b6816f`.
- Vosk Android 0.3.75 y JNA 5.18.1: dos `.so` ELF AArch64, 4 y 2 segmentos de carga, todos con alineación de 16 KB. Entradas sin comprimir, verificadas con `zipalign -c -P 16 4` y comprobación del offset real. Se excluyó ARMv7: el binario publicado de Vosk para ese ABI solo alinea a 4 KB, y no constan las ABI reales de los equipos. Compatibilidad con 16 KB comprobada en el binario y empaquetado, **no ejecutada en un sistema de 16 KB**.
- `vosk-model-small-es-0.42`: ZIP oficial de 39.817.833 bytes y 14 archivos que suman 60.286.598 bytes al extraerlos. SHA-256 fijado. Reservar alrededor de 200 MB durante descarga e instalación.
- Nueve pruebas JVM aprobaron: extracción real, reutilización válida, detección/reparación de un modelo incompleto, cancelación, huella errónea, ZIP con ruta indebida, límite de bytes y contenido faltante. La verificación estática examinó manifiesto, ABI, firma, alineación, huella del modelo y ausencia de referencias al reconocedor remoto. No se ejecutaron AudioRecord, Vosk, la interfaz ni la instalación en Android. No hay pruebas físicas hechas por el desarrollador.
- Los 23 archivos del árbol de CHACHI 0.2.2 coinciden con el ZIP original de fuentes y su APK conserva SHA-256 `ce19aa78e61ebc0a3903edb41055d3fda8c1a8cc0abdfcccc4d40700497b076b`. Ningún dispositivo, instalación ni red del notebook fue modificado.

## Licencias

[Vosk Android 0.3.75, POM de Maven](https://central.sonatype.com/artifact/com.alphacephei/vosk-android/0.3.75): Apache 2.0. [JNA 5.18.1](https://github.com/java-native-access/jna/blob/5.18.1/LICENSE): Apache 2.0 o LGPL 2.1 o posterior; opción Apache para esta prueba, con aviso de libffi. [Modelo español](https://alphacephei.com/vosk/models): Apache 2.0; se preserva README de AC Technologies LLC. En `licenses/` están los avisos revisados, incluidos componentes nativos identificados en la receta de Vosk; queda pendiente cerrar la procedencia y los avisos exactos del binario nativo precompilado antes de una publicación pública. No se incluyó el código de la demo oficial en esta app independiente.

Para probar sin cable, ver `GUIA-PRUEBA-VOSK.md`.
