# Guía de continuidad para otro agente o desarrollador

**Producto:** CHACHI, compañera Android en español latino para un adulto mayor. Una conversación, un micrófono, una agenda. Su objetivo es ayudar sin convertir la interacción en un formulario. [Repositorio](https://github.com/MarketAbra/CHACHI), rama `main`; [fuentes de la APK entregada exactas](https://github.com/MarketAbra/CHACHI/tree/6ff83084a3975edef9484f674944c1f2ba04a2a5/CHACHI-0.3.3). La fuente en `main` tiene cambios de auditoría **sin nueva APK**. No confundir binarios previos, fuentes candidatas ni diagnóstico independiente.

## Lectura rápida del código

- Entrada/UI/rotación/agenda: `CHACHI-0.3.3/src/app/chachi/companero/MainActivity.java`; decisiones `ChachiController.java`, `Dialogue.java`, `Local.java`, `AgendaText.java`.
- Micrófono/pitido: `Voice.java`, `SpeechInput.java`, `VoiceFlow.java`, `ModelFiles.java`. Voz de salida: `LocalTts.java` y `TtsPolicy.java`. Resolver bloqueo TTS con red es el siguiente trabajo, no retirar aislamiento por reflejo.
- Agenda y alarmas: `Reminders.java`; credenciales: `Vault.java`; ajustes: `AiConfig.java`, `OnlineActivity.java`; proveedor/consentimiento: `PublicQuery.java`, `OnlineAssistant.java`, `OnlineCall.java`, `ProviderChain.java`, `GroqProvider.java`, `OpenRouterProvider.java`.
- La agenda, notas y compras funcionan según el usuario; protegerlo. Los cuentos remotos reportados son cortos; no hay búsqueda meteorológica/deportiva/noticias. No hay wake word, historial persistente ni sincronización. Ver [arquitectura](ARQUITECTURA.md), [voz](VOZ_Y_CONVERSACION.md), [calidad](PRUEBAS_Y_CALIDAD.md), [seguridad](SEGURIDAD_Y_PRIVACIDAD.md) y [plan](PENDIENTES_Y_HOJA_DE_RUTA.md).

## Preparación y pruebas (sin firma)

```bash
git clone https://github.com/MarketAbra/CHACHI.git
cd CHACHI/CHACHI-0.3.3
bash tests/test-local.sh
bash tests/test-regex-startup.sh --icu  # Python 3 y bibliotecas ICU4C del host
bash tests/test-voice-flow.sh
HOST_JSON_JAR=/ruta/org-json-20240303.jar bash tests/test-online.sh
```

JDK 17; `HOST_JSON_JAR` puede provenir de `org.json:json:20240303` en Maven Central, no se empaqueta. El modelo/dependencias están declarados y anclados por hash en `dependencies.tsv`; comprobarlos con el script antes de usar. Tests de modelo: compilar `src/app/chachi/companero/ModelFiles.java` y `tests/app/chachi/companero/ModelFilesTest.java` con `javac --release 11 -d` a un directorio temporal; ejecutar `app.chachi.companero.ModelFilesTest` pasándole la ruta del ZIP Vosk. `tests/emulator/src/app/chachi/companero/Smoke.java` prueba componentes en Android mediante instrumentación; `tests/emulator/build-test.sh` requiere `classes.jar`, SDK, firma y directorio de salida. Para una ejecución real en emulador/dispositivo controlado, probar en perfil ficticio, instalar la app y test compatibles, usar `adb shell am instrument -w app.chachi.companero.pruebas/app.chachi.companero.Smoke` tras verificar nombre en manifiesto de test; nunca usar datos privados para pruebas.

## Compilar y producir actualización (solo si procede)

1. Instalar platform Android 35 y build-tools 35.0.0 (o fijar `CHACHI_BUILD_TOOLS`), JDK 17, Python 3, GNU coreutils, zip/unzip/curl. `build.sh` descarga y verifica dependencias si no están en `CHACHI_DEPS`. `CHACHI_BUILD_DIR` define la salida.
2. **No hay firma privada en GitHub ni debe haberla.** El propietario debe custodiar la clave original y usar su alias `chachi`; `CHACHI_KEYSTORE` es una ruta local y `CHACHI_SIGN_PASSWORD` se inyecta por entorno protegido, no en chat ni logs. El script aborta si el certificado no es `874de47959b7dc9003e13c55db6a24f93e1d1b6d90033d810e311673b7268bfe`. Confirmar que el propietario tiene custodia antes de depender de una sesión temporal. No generar una clave nueva para reemplazarla.
3. Para distribuir una versión nueva, incrementar `versionCode` en manifiesto y actualizar nombre en `build.sh` y expectativas de verificación como un cambio deliberado de release. Solo entonces correr `bash build.sh`; validar con `apksigner verify --verbose --print-certs`, `zipalign -c -P 16 4`, `tests/test-egress.sh APK` y huella SHA-256. El estado auditado conserva deliberadamente código 8; no reeditarlo como actualización de 0.3.3.
4. En Samsung Android 13 ARM64, abrir APK desde Descargas → **Actualizar**. No desinstalar si no permite: comprobar versión y certificado primero. Confirmar agenda intacta y la matriz de [pruebas](PRUEBAS_Y_CALIDAD.md). Pasar a HONOR solo después. Documentar qué se ejecutó, equipo y versión sin incluir datos del usuario.

## Decisiones que no se deben cambiar sin autorización

Mismo paquete y firma; fecha/citas/notas/compras y micrófono locales; sin backend, Firebase/Supabase, pago obligatorio, telemetría ni permisos de más; solo texto público con vista previa exacta y destinos **por consulta**; no retransmitir automáticamente historial/audio ni habilitar un respaldo sin autorización. No limpiar datos, reclasificar registros o introducir migración por conveniencia. Usar voz latina; no sustituir Vosk sin necesidad y mediciones.

## Preguntas de producto para el momento oportuno

Antes de implementar: ¿qué comuna/localidad pública se usará para clima?, ¿qué torneos de Colo Colo se necesitan?, ¿se mantendrá el uso personal no comercial?, ¿qué medios/formatos se prefieren?, ¿qué voz y duración entiende mejor el usuario?, ¿existe copia segura de la firma bajo custodia del propietario? No solicitar secretos por chat, no pedir datos personales para ensayar y no contratar servicios. Prioridad técnica: prototipo TTS que funcione con red y no saque texto del teléfono; después validar en Samsung y diseñar clima con datos trazables.
