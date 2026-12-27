# CHACHI 0.1 · Informe de entrega

**APK familiar de prueba, no versión aprobada para uso habitual.** Paquete `app.chachi.companero`, SDK objetivo 35 (Android 15), Android 13 mínimo. Construido fuera del computador del usuario, con JDK 17 y herramientas Android 35. No se crearon cuentas ni se activaron servicios de pago. No se instaló en el HONOR.

## Verificado

- APK compilado, firmado y validado por `apksigner` (firma v3); alineación verificada.
- **21 comprobaciones automatizadas sin red** aprobadas: elección de búsqueda o agenda, ejemplos de bloqueo de texto privado, y clasificación de errores para usar o no un respaldo. No prueban que todas las frases privadas puedan detectarse ni que un proveedor externo funcione.
- Revisión de código: el micrófono usa solo el servicio local `es-US`, con modo avión y Wi-Fi/red aparente apagados, y la transcripción no se dirige a las solicitudes web. La aplicación completa requiere permiso de internet por la conversación escrita y la búsqueda. Los APK anteriores probaron la capacidad de voz del HONOR, no esta compilación.
- SHA-256 del APK: `611f495b6a05018b5520ba29e2223827d900bb1fa54df3cb6af1c81469e130e6`.

## Emulador Android 15: intento realizado, resultado no aprobado

El emulador oficial no pudo utilizar aceleración (KVM no disponible en este entorno). En el segundo intento, por software, la conexión de diagnóstico llegó a reconocer el emulador y Android inició algunos servicios, pero no completó el arranque. La instalación del APK no devolvió confirmación antes del límite y no fue posible abrir la aplicación ni ejecutar la prueba funcional. **No hay pruebas funcionales aprobadas en emulador para esta compilación.** El código de las pruebas fue empaquetado con el proyecto para repetirlas en un emulador operativo.

## Pendiente de verificar con cuentas reales y el HONOR

| Prueba | Qué debería ocurrir |
|---|---|
| Instalar y abrir la APK en el HONOR | CHACHI abre con texto grande y no toca los diagnósticos anteriores. |
| Voz local sin internet | En modo avión y con Wi-Fi apagado, el micrófono entiende «Cuéntame un chiste». Confirmar que habla con la voz femenina española esperada. Con internet, el micrófono debe rechazar la prueba y ofrecer escribir. |
| Conversar con varios turnos | Tras configurar Groq Free, responde en español y conserva el hilo breve. No se ha llamado a la API ni validado la cuota de la cuenta. |
| Buscar y citar | Tras configurar Tavily Researcher, se muestran enlaces a las fuentes. Si el dato no aparece o es antiguo, no debe afirmarse como actual. No se ha llamado a Tavily. |
| Cortar y recuperar internet | Sin red quedan entretenimiento y agenda; al volver la red se pueden enviar nuevos mensajes escritos. No se reenvían transcripciones ni consultas antiguas. |
| Cuota y respaldo | El código contempla fallos recuperables y pruebas de reglas. No se agotaron cuotas reales ni se probaron dos cuentas configuradas. |
| Aviso bloqueado y tras reinicio | Permitir notificaciones y acceso a alarmas exactas si se quiere precisión; guardar una cita ficticia futura. Verificar pantalla bloqueada, reinicio con desbloqueo posterior y ahorro de batería. No usar como único aviso de medicamentos. |

## Implementado en el código

Pantalla principal en español; reconocimiento local de prueba; voz de salida local; cuentos, chistes, anécdotas; conversación escrita con consentimiento y contexto breve en memoria; búsqueda separada con fuentes; menú familiar protegido con bloqueo de pantalla, hasta tres espacios y almacenamiento de credenciales en Android Keystore; agenda privada y avisos con restauración después de reiniciar y desbloquear. Implementado no significa validado de extremo a extremo.

Queda fuera de esta compilación: reconocimiento con red activa, fechas y horas interpretadas libremente por dictado (la voz abre el formulario, se termina por pantalla), proveeduría especializada de deportes y clima, copia de seguridad de la agenda, firma de distribución definitiva y uso clínico. No puede garantizarse que un filtro de texto detecte todos los datos personales ni que una clave sea imposible de extraer de un dispositivo comprometido. Probar solo con información ficticia hasta aprobar el equipo y la firma de continuidad.

La guía README del código fuente incluye pasos de instalación, configuración y enlaces a las condiciones publicadas de Groq y Tavily. No contiene credenciales ni el almacén privado de firma.
