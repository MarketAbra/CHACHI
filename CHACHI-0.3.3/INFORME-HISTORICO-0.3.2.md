# CHACHI 0.3.2 — IA conversacional optativa, versión de prueba

**Integración real implementada.** No se ejecutó una conversación autenticada: se necesita una clave del usuario, ingresada solo en la app. Una consulta HTTPS de comprobación a `/openai/v1/models`, sin credencial ni texto del usuario, obtuvo HTTP 401. Esto verifica alcance del endpoint y requisito de autorización, no una respuesta del modelo. No se ejecutó la APK en Android.

## Proveedor y coste

GroqCloud Free [publica un plan de $0](https://console.groq.com/settings/billing/plans). Su [documentación de facturación](https://console.groq.com/docs/billing-faqs) pide un medio de pago para **subir** a Developer; no se debe subir de plan. La [tabla Free consultada](https://console.groq.com/docs/rate-limits) lista `openai/gpt-oss-20b` con 10 solicitudes/min, 100 solicitudes/día, 8.000 tokens/min y 200.000 tokens/día; se aplica el primer límite, por organización, y la cuota real puede variar. La app no puede verificar el plan asociado a una clave. Usa exclusivamente una cuenta Free y no habilites facturación. Un 429 muestra la limitación y no reintenta automáticamente ni cambia de proveedor. [API de Chat Completions](https://console.groq.com/docs/api-reference#chat-create-chat-completion). La respuesta es generativa; puede equivocarse. No hay buscador ni noticias, resultados o marcadores en tiempo real. La [política de datos de Groq](https://console.groq.com/docs/your-data) describe el tratamiento de los mensajes y metadatos: no considerar un servicio remoto lugar para datos personales.

## Cambios y privacidad

- `OnlineActivity.java` es una pantalla no exportada, separada de la agenda y del chat local: IA desactivada por defecto, alta de clave, consentimiento al habilitar, dictado opcional Vosk, borrador editable, vista previa y confirmación explícita para cada envío. Cancelar o volver no reenvía. El aviso de red aparece antes de la petición. El dictado no envía nada. El filtro de expresiones comunes es una barrera adicional, no distingue toda información personal que alguien escriba o dicte; revisar el texto exacto sigue siendo obligatorio.
- `ChatProvider.java`, `GroqProvider.java`, `OnlineCall.java` y `PublicQuery.java`: interfaz para incorporar proveedores sin tocar el motor local; solo Groq implementado. Un POST HTTPS al endpoint fijo, sin redirecciones ni reintento automático. El cuerpo contiene una instrucción fija y **una sola consulta**; la clave solo va en la cabecera de autorización. No hay acceso a notas, agenda, grabaciones, historial, identificación personal ni herramientas de dispositivo. El proveedor solo produce texto y no ejecuta acciones en CHACHI. No se simula respuesta cuando no hay servicio.
- `Vault.java` se reutiliza sin cambios para guardar la clave cifrada con AES-GCM y una clave de Android Keystore, bajo un identificador separado de cualquier guardado anterior. La clave no se muestra después de guardarla, no se incluye en APK/fuentes ni se escriben logs con ella.
- `MainActivity.java` añade el botón IA y no cambia `answer()` de la conversación/agenda. `Voice.java` y `SpeechInput.java`: en la pantalla IA se habilita solo la captura PCM de Vosk aunque haya red; la ruta Android dedicada normal conserva modo avión, y nunca se usa el reconocedor general. `LocalTts.java` permanece intacto: para oír una respuesta online, tras recibirla activar modo avión, apagar Wi-Fi y pulsar **Leer respuesta sin conexión**. No se delega texto al TTS de Android con Internet activo. No se requieren servidores propios, Firebase ni Supabase.
- `AndroidManifest.xml` añade `INTERNET` para la llamada optativa, conserva bloqueo de tráfico HTTP sin cifrar y `allowBackup=false`. Paquete `app.chachi.companero`, versionCode 7 (0.3.1: 6), Android 13+, ARM64 con alineación 16 KB. Vosk, modelo, agenda, notas, compra, autenticación local y rotación conservan comportamiento y no requieren migración. Sin acceso automático a temas de una ronda previa: cada consulta deberá traer el contexto público que se quiera enviar.

## Resultados

- **320 comprobaciones JVM:** 288 anteriores y 32 del modo IA (aceptación/rechazo, contenido del JSON, validez de clave, cancelación y códigos HTTP). **8 casos ICU4C** adicionales en el host. `tests/test-online.sh` usa `org.json:json:20240303` de Maven Central como jar **solo de prueba JVM**; Android usa su propio `org.json`.
- APK compilada y verificada: firma v3, mismo paquete, ELF y entradas ZIP alineados a 16 KB, modelo y manifiesto. Verificación estática de que solo el proveedor añade ruta TLS y que no referencia almacenes, ni capturador ni historial. Pruebas de instrumentación Android compiladas, no ejecutadas. Pendientes: primera consulta con cuenta Free, actualización y datos previos, dictado en ambas pantallas, respuesta hablada y cambio de red en el Samsung.
- Los 50 archivos y la APK de 0.3.1 coinciden con la entrega anterior. El HONOR no se modificó.

## APK

- `CHACHI-0.3.2-prueba.apk`, 50.251.176 bytes, SHA-256 `6ab417498ce74a3f9408f043757a9de8795aa19cd588ca4634291e6f5f689101`.
- Certificado original SHA-256 `874de47959b7dc9003e13c55db6a24f93e1d1b6d90033d810e311673b7268bfe`.
