# CHACHI 0.2 · Conversación y agenda

Actualización de la aplicación Android 0.1, no una aplicación distinta. Conserva el nombre de paquete, la firma comprobada de la APK 0.1, el archivo de agenda, la configuración familiar y el almacenamiento de claves. Android 13 o posterior; equipo de prueba objetivo: HONOR X5c Plus con Android 15. No borres la versión instalada para actualizar. Se entrega como APK de prueba firmada **no validada en Android**, para que puedas probarla en el HONOR. Consulta `INFORME-0.2.md`.

## Conversar

- Abre CHACHI. La pantalla tiene el hilo, un campo para escribir, **Hablar** y **AGENDA Y NOTAS**. Para enviar texto, usa **Enviar** (↵) en el teclado. No hay botones para elegir cuento, chiste, búsqueda o planificación.
- Para hablar, usa modo avión con Wi-Fi apagado. Di, por ejemplo, «Es un bonito día», «Cuéntame un cuento» o «Cuéntame un chiste». Después de un cuento o chiste puedes decir «Otro».
- El hilo muestra por separado «Tú» y «CHACHI». La transcripción no se usa como respuesta. Las respuestas en línea y los resultados de una búsqueda aparecen identificados. El hilo visible está en memoria, no se guarda en disco y se limpia al salir de la aplicación (cuando pasa a segundo plano).
- Sin red, la conversación libre es limitada: hay algunas respuestas locales, entretenimiento e instrucciones de agenda, **no** un modelo de lenguaje general. Si no puede verificar un dato sin conexión, lo dice. No es necesario configurar IA para usar la agenda, los cuentos o los chistes.

## Agenda y notas

- «Voy a comprar pan, cigarros, fideos y azúcar. Recuérdame en media hora»: debe mostrar y leer los cuatro productos y la hora calculada. Responde **«Sí»** para guardar o **«No»** para cancelar. Se puede confirmar escribiendo o, en modo avión, volviendo a pulsar Hablar. Un borrador que no confirmes vence en cinco minutos o al salir del chat; no programa nada.
- «Mañana tengo control médico»: debe preguntar la hora sin inventarla. Di, por ejemplo, «a las diez de la mañana». Revisa el día y hora que anuncia antes de confirmar. «¿Qué compromisos tengo mañana?» consulta el teléfono sin salir del chat.
- Puedes escribir o decir «Anota una nota: regar las plantas», «Compras: pan y leche» o agregar notas y listas manualmente. Las notas sin fecha no programan avisos. Usa el formulario manual para las fechas o expresiones que CHACHI no entienda. En el chat se admiten plazos y fechas frecuentes (por ejemplo, hoy, mañana, pasado mañana o `27/01/2027` y una hora); no se promete interpretar cualquier fecha coloquial. Si una hora es ambigua («a las ocho»), pregunta si es de mañana o de tarde; si falta el día, lo pregunta. Los cumpleaños y onomásticos se anotan como entradas con fecha; no se repiten automáticamente cada año.
- **AGENDA Y NOTAS** permite agregar, consultar, editar y eliminar. Ahí aparece la fecha y hora actual y se habilitan notificaciones o avisos exactos. Para una cita pasada, el formulario permite cambiarla a una fecha futura. Comprueba los avisos con pantalla bloqueada y tras reiniciar y desbloquear. Sin permiso de alarmas exactas pueden retrasarse. No uses una APK de prueba como único aviso de medicamentos.

## Privacidad y configuración familiar

- La app conserva la infraestructura original: reconocedor Android local `es-US` (solo modo avión con Wi-Fi apagado), voz local y agenda privada sin respaldo en la nube. No sube voz ni transcripciones al proveedor. Solo el texto **escrito** puede enviarse a internet si se habilita. Agenda, notas, preguntas sobre compromisos y compras detectadas van por una ruta local. El filtro de datos personales no es infalible: no escribas información sensible en el chat con internet.
- Para configurar, ve a **AGENDA Y NOTAS → Configuración familiar**, desbloquea con el PIN/patrón del teléfono y revisa el permiso de consultas escritas. La app no recibe tu PIN. Las claves se guardan protegidas con Android Keystore; no entran en el código ni en el APK.
- Se conservan Groq, OpenRouter y Tavily, con los mismos límites de configuración y respaldos. Antes de introducir una clave, comprueba el plan de la cuenta en [Groq](https://console.groq.com/settings/billing/plans), [OpenRouter](https://openrouter.ai/pricing) o [Tavily](https://www.tavily.com/pricing). No habilites planes de pago para esta prueba. El proveedor maneja su propia política de datos. No pegues credenciales en el chat ni en GitHub.
- La búsqueda en línea solo muestra enlaces de resultados recibidos. Si no hay fuentes o no se puede confirmar la respuesta, CHACHI lo indica. No se ha probado la disponibilidad efectiva de cuentas y proveedores en esta revisión.

## Compilar y ejecutar las pruebas

Java nativo, JDK 17, Android SDK 35 y Build Tools 35. El almacén privado de firma se provee fuera del proyecto. `build.sh` usa `ANDROID_SDK_ROOT`, `CHACHI_KEYSTORE` y `CHACHI_SIGN_PASSWORD` como en 0.1; `CHACHI_BUILD_TOOLS` permite indicar otra ruta para las herramientas ya instaladas. No publiques contraseñas ni claves junto al proyecto.

- `bash tests/test-local.sh`: pruebas sin red en Java (intenciones, diálogo y formateo de agenda).
- `bash tests/emulator/build-test.sh`: compila el APK de instrumentación. Ejecutarlo en un emulador de prueba limpio y sin red. Los casos de voz de instrumentación inyectan el texto que recibiría la app; no validan el reconocimiento acústico ni la voz de salida del HONOR.
EOF