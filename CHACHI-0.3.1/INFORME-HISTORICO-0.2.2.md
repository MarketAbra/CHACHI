# CHACHI 0.2.2 — Informe técnico del parche de arranque

**APK de prueba firmada. El parche pasó pruebas de código y binario en el host; el arranque en Android 13 sigue pendiente de comprobación.**

## Evidencia y causa

El registro ADB aportado por el usuario corresponde a un Samsung Galaxy A12 SM-A127M, Android 13, con CHACHI 0.2.1: `MainActivity.onCreate()` dispara la inicialización de `Dialogue`, y `Dialogue.<clinit>` falla en la línea 18 con `IllegalArgumentException: UNICODE_CHARACTER_CLASS flag not supported`. Se cotejó el punto de partida byte a byte con el ZIP de [CHACHI 0.2.1](https://github.com/MarketAbra/CHACHI/tree/10cf494795ebc48d1f038348cf12aa674b9bc955/CHACHI-0.2.1).

En `src/app/chachi/companero/Dialogue.java`, las inicializaciones de `APPOINT` (línea 18) y `EVENT` (línea 19) pasaban `Pattern.UNICODE_CHARACTER_CLASS` como segundo argumento de `Pattern.compile`. La primera falla antes de alcanzar la segunda. Se eliminó exactamente ese argumento en ambas declaraciones. **Las cadenas de las expresiones regulares no cambiaron**, incluidos sus límites de palabra, alternativas y `(?iu)`. No se agregó un flag alternativo ni se atrapó la excepción. La [referencia oficial de `Pattern`](https://developer.android.com/reference/java/util/regex/Pattern#UNICODE_CHARACTER_CLASS) documenta que Android usa clases Unicode por defecto y no admite ese flag; el [código de AOSP Android 13](https://android.googlesource.com/platform/libcore/+/refs/tags/android-13.0.0_r1/ojluni/src/main/java/java/util/regex/Pattern.java) lo excluye de las opciones admitidas.

El único archivo Java de producción que cambió fue `Dialogue.java` y solo en esas dos llamadas. La agenda, almacenamiento, voz, privacidad, cancelaciones y demás lógica no cambiaron. En `AndroidManifest.xml`, línea 2, se actualizaron solo `versionCode` (3 → 4) y `versionName` (`0.2.1-prueba` → `0.2.2-prueba`); `build.sh` solo cambia el nombre del APK. Se añadieron pruebas de host, sin dependencias nuevas en la app. El ZIP incluye la copia histórica del informe 0.2.1, claramente identificada como tal.

## Pruebas ejecutadas y pendientes

| Comprobación | Resultado |
|---|---|
| Suite existente `bash tests/test-local.sh` | **214 comprobaciones aprobadas**: 21 reglas, 103 de diálogo y 90 de agenda/fechas/cancelación del parche anterior. |
| `bash tests/test-regex-startup.sh` | **5 comprobaciones aprobadas**: carga real de `Dialogue` y respuesta local en la JVM; casos positivos con acentos y negativos con palabras pegadas para `APPOINT` y `EVENT`. |
| `bash tests/test-regex-startup.sh --icu` | Se compilaron los **12 patrones estáticos** reales con ICU4C 67 del host, y pasaron **8 casos** de ambos patrones modificados, incluidos acentos, espacio Unicode y límites. Es una comprobación adicional del motor, no Android 13 ni su envoltorio Java. La compatibilidad del flag se contrastó por separado con la fuente AOSP. |
| `build.sh` y `tests/emulator/build-test.sh` | Se compilaron el APK de la app y el de instrumentación. Se verificaron alineación, firma v3 y metadatos de la app. |
| `tests/test-egress.sh` | Pasaron **5 verificaciones estáticas**: fuente y APK sin `INTERNET`; sin cliente remoto ni referencias a los transportes comprobados en el DEX; se mantienen las comprobaciones de voz en modo avión. |
| Dispositivo o emulador Android 13 | No se dispuso de equipo conectado ni emulador Android 13 funcional. **No se ejecutaron** instalación/actualización, apertura de la actividad en Android, conservación real de agenda, interfaz, dictado ni avisos. No se hizo captura de tráfico. |

## APK entregada

- Archivo: `CHACHI-0.2.2-prueba.apk`.
- SHA-256 del **archivo**: `ce19aa78e61ebc0a3903edb41055d3fda8c1a8cc0abdfcccc4d40700497b076b`.
- Paquete: `app.chachi.companero`. `minSdkVersion=33` (Android 13), `targetSdkVersion=35`, `versionCode=4`.
- SHA-256 del **certificado** en 0.2.1 y 0.2.2, comprobado con `apksigner`: `874de47959b7dc9003e13c55db6a24f93e1d1b6d90033d810e311673b7268bfe`.

La misma identidad y firma y un número de versión mayor permiten presentar la APK como actualización sobre 0.2.1. El parche no cambia ni migra el almacenamiento. En el Samsung, elige **Actualizar** y comprueba que abre y que las entradas previas siguen visibles. Si el instalador no ofrece actualizar, **no desinstales la versión instalada ni borres sus datos**. Si la app aún se cierra, comparte el nuevo bloque `FATAL EXCEPTION` sin información personal.
