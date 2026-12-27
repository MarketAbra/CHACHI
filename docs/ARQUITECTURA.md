# Arquitectura e ingeniería

Fuente principal: [`CHACHI-0.3.3`](../CHACHI-0.3.3/), paquete Java `app.chachi.companero`, 22 clases, una app Android de vistas programáticas, sin recursos de interfaz XML propios, Kotlin, Gradle ni Android Gradle Plugin. `tests/emulator/` es instrumentación aparte, no un módulo en la APK. Java 17 en host, `javac --release 11` para app (instrumentación Java 8); Android SDK/API objetivo 35, mínimo 33. `build.sh` usa `javac`, `jar`, `d8`, `aapt`, Python, `zipalign -P 16` y `apksigner`. Vosk Android 0.3.75, JNA 5.18.1 y modelo `vosk-model-small-es-0.42` verificados mediante `dependencies.tsv`; ELF ARM64 y bibliotecas sin comprimir. `org.json` nativo Android; JAR de host solo en pruebas. `licenses/` contiene avisos empaquetados.

```mermaid
flowchart TD
    U[Hablar o escribir en MainActivity] --> I{Entrada}
    I -->|Micrófono| V[Voice → SpeechInput → pitido → Android dedicado aislado o Vosk]
    I -->|Texto| A[MainActivity.answer]
    V --> A
    A --> C[ChachiController.decide → Dialogue.accept]
    C -->|Abrir, resolver, consultar, guardar| L[MainActivity: AgendaText / Reminders]
    C -->|General y publicable| P[PublicQuery + coincidencias locales + vista previa del texto y destinos]
    P -->|No autoriza| L
    P -->|Autoriza| O[OnlineAssistant → ProviderChain]
    O --> G[Groq u OpenRouter; uno por proveedor autorizado]
    G --> R[MainActivity.reply: texto y solicitud de lectura]
    L --> R
    R --> T[Voice → LocalTts → Android TTS si está aislado]
```

1. `MainActivity.send`/`startMic` llaman `answer`; `Voice` selecciona un `SpeechInput`, `VoiceFlow` controla preparación, audio, pausa y final. `ModelFiles` valida y extrae el modelo local.
2. `ChachiController.decide` y `Dialogue.accept` clasifican (`OPEN/AGENDA/SAVE/SAY/SEARCH/CHAT`). El controlador no realiza E/S. `Dialogue` guarda contexto corto y borrador en RAM; el consentimiento local es distinto de la autorización remota. `AgendaText.summary` y `Reminders` hacen lectura/renderizado/persistencia.
3. `MainActivity.offerExternal` muestra el texto original (también si en el código de auditoría se omite el vocativo para clasificar); no transforma el texto que el usuario autoriza. `OnlineAssistant.send` cruza destinos aprobados con habilitados y valida conectividad y privacidad. `ProviderChain.complete` limita los intentos; los adaptadores devuelven texto sin ejecutar herramientas.
4. `MainActivity.reply` registra el texto y llama `readAloud`. `LocalTts.speak` no sintetiza cuando `Voice.airplane()` es falsa. `lastExternal` ofrece relectura desconectada; no es almacenamiento persistente.
5. La UI mantiene máximo ocho líneas de presentación en RAM, no ocho turnos. `Dialogue` conserva un tema breve, contadores y borrador (caduca a los 5 min al reevaluarlo). No hay historial remoto ni memoria semántica. Rotación habitual manejada por `configChanges`; si se recrea por configuración, `RotationState` retiene líneas, borrador y texto escrito en inicio, no `lastExternal`, diálogo de autorización o consulta activa. `onStop` detiene escucha, voz y red; normalmente limpia chat al ir al fondo, con excepciones para giro/apertura de ajustes IA. Muerte de proceso no restaura conversación; no confundir con pérdida de agenda.

## Interfaz y dispositivos

`MainActivity` tiene título 32 sp, respuestas 22 sp, campo 21 sp, botón principal de al menos 70 dp y secundarios de 56 dp. Paleta clara con verde oscuro; estados de lectura/escucha y respuestas anuncian contenido mediante live regions. Controles visibles: Hablar/Detener, AGENDA Y NOTAS, Ajustes IA, relectura si hay respuesta externa; el envío de texto depende de la acción del teclado. Falta medir contraste con distintos temas, TalkBack, escalado, recorte horizontal y tamaño táctil real; probar navegación con teclado, volumen y mensajes en lenguaje simple. En escucha, giro sin recreación no la detiene por sí solo; con recreación se cancela y el diseño busca informar para iniciar otra escucha. No verificado en 0.3.3 en cada equipo.

Samsung SM-A127M/Android 13 y HONOR X5c Plus/Android 15/MagicOS 9, 4 GB según inventario del usuario: cumplen nivel de OS, no prueba integral. Solo ARM64; 16 KB es alineación verificada de APK/ELF, no garantía de que el sistema corra voz/alarma. SDK 35 exige comprobar insets, permisos de alarmas y notificaciones, volumen, políticas de batería y permisos del fabricante. No se comprobó consumo de CHACHI integrada. APK entregada ≈50,25 MB; el modelo se extrae a ≈60,29 MB adicionales (espacio temporal adicional posible).
