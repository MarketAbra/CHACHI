# CHACHI 0.3.1 — Corrección sobre 0.3.0

**APK firmada de prueba.** El usuario confirmó que 0.3.0 se instaló en el Samsung Galaxy A12 Android 13, transcribió con Vosk en modo avión sin Wi-Fi y reprodujo los problemas de respuesta hablada, intenciones, rotación y rótulo de desbloqueo. La nueva APK no se instaló en el Samsung ni en el HONOR durante esta entrega.

## Cambios

- `LocalTts.java`, `TtsPolicy.java`, `Voice.java`, `MainActivity.java`: la 0.3.0 limitaba la voz local a `es-US` y no mostraba qué ocurría si la síntesis no se iniciaba o fallaba. No hay medición que establezca cuál era la condición exacta del Samsung. Ahora se comprueban las voces locales instaladas: se prefiere español de EE. UU., seguido por Chile y otras variantes latinoamericanas. Se excluyen español de España, voces que piden red y voces no instaladas. Se prueban motores instalados si el predeterminado no ofrece una voz admisible. El texto se muestra primero siempre; se controla inicio, final, error, parada y expiración de la lectura. Si no puede hablar, se muestra el motivo, sin perder el texto. La lectura se ejecuta con modo avión y Wi-Fi apagado; si cambia la conexión, se detiene. No se usa un proveedor de conversación, no se solicitan descargas y no se habilita red.
- `Dialogue.java`, `AgendaText.java`: compras y notas se clasifican antes de fechas y se guardan sin fecha tras una confirmación. Consultas de compras/notas/agenda leen entradas locales. Se conserva «recuérdame comprar…» como solicitud de **recordatorio** cuando se pide explícitamente. No se cambió el formato de los registros: las compras usan el prefijo `Compras:` y las notas y listas sin aviso conservan fecha `0`. Citas y recordatorios usan la misma escritura y programación anteriores.
- `Dialogue.java`: se reconocen fechas completas numéricas y expresiones como «veintitrés de marzo de dos mil veintisiete», además de hoy, mañana, pasado mañana y determinados días de semana. Se soportan horas habladas como «tres y media» y «quince treinta». Si una hora admite mañana o tarde se pide aclaración. Si el día ya pasó se retiene el asunto y se pide otro año o fecha; no se usa automáticamente otra fecha ni una hora antigua. Una corrección válida muestra un nuevo resumen y exige otro «Sí». Una negativa descarta el borrador.
- `AndroidManifest.xml`, `MainActivity.java`: al girar normalmente, Android conserva la misma actividad, historial, borrador y sesión de voz. Si Android debe recrear la actividad por un cambio de configuración, se retienen conversación y borrador solo en memoria y se detiene la escucha; se pide volver a pulsar Hablar en vez de volver a abrir el micrófono. Salir normalmente de la aplicación no crea un historial persistente.
- `MainActivity.java`: «Configuración familiar» usaba Keyguard del teléfono actual; «HONOR» era texto fijo. El rótulo corregido indica este teléfono. Android sigue validando PIN, patrón o contraseña del equipo actual. Sin bloqueo seguro, se muestra cómo configurarlo; no se simula un acceso exitoso. Agenda, conversación, compras y notas no dependen de esa autenticación.
- `Reminders.java`, `Vault.java`, `SpeechInput.java`, `VoiceFlow.java`, `ModelFiles.java`, `Local.java` y las bibliotecas y pesos de Vosk son idénticos a 0.3.0. Mismo formato privado `agenda.json`, sin migración. No se cambió el capturador ni la secuencia que separa pitido y lectura de tramas.

## Evidencia y cobertura

| Requisito | Evidencia disponible |
|---|---|
| Cuento, compras y notas, solicitud de cita | Regresiones en JVM con las frases comunicadas, categorías separadas, productos con fecha 0, confirmación y fecha/hora esperada. El cuento devuelve el texto que se entrega a TTS. No se ejecutó Vosk ni se oyó una respuesta en 0.3.1. |
| Compras/cita al volver a abrir; rotación con confirmación pendiente | Instrumentación compilada con transcripción inyectada, verificación de almacenamiento, giro y reapertura. **No ejecutada**: ADB sin dispositivos. No ejecutar este fixture sobre datos reales; se diseñó para instalación limpia. |
| Pitido fuera de la transcripción | Código de captura/pitido idéntico al anterior, 20 casos JVM de flujo y orden verificado en código. Todavía falta prueba acústica de 0.3.1. |
| Voz y privacidad | Política de exclusión de voces remotas probada en JVM; código de síntesis con control de red, inicio, error y fin revisado; manifiesto y APK sin `INTERNET`, sin referencias a la API de reconocimiento general examinada. No se verificó audibilidad, selección del motor o ausencia de tráfico con un teléfono. |
| Recuento | **288 comprobaciones JVM**: 214 anteriores de reglas/diálogo/agenda, 40 de 0.3.1, 5 de inicio, 9 de modelo y 20 de flujo de voz. **8 casos ICU4C** adicionales con 16 patrones compilados en el host. |
| Integridad | 45 archivos y APK firmada de 0.3.0 intactos. Vosk y JNA ARM64 sin cambios, `PT_LOAD` y APK alineados a 16 KB. |

## APK

- `CHACHI-0.3.1-prueba.apk`, **50.234.792 bytes**.
- SHA-256 APK: `99d0830c434a62a8a949b6e7a09f75ba3b40a43421f158b7f73409995becc02b`.
- Paquete `app.chachi.companero`, versión `0.3.1-prueba`, **versionCode 6** (0.3.0: 5), minSdk 33, ARM64.
- Firma v3 verificada; SHA-256 del certificado original: `874de47959b7dc9003e13c55db6a24f93e1d1b6d90033d810e311673b7268bfe`.
