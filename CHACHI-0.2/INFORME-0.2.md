# CHACHI 0.2 · Cambios y validación

## Base y diagnóstico

Actualización del [código de CHACHI 0.1](https://github.com/MarketAbra/CHACHI/tree/0bb2edb61641ef0b9994edf8805b96e4e40c4920/CHACHI), que el usuario confirmó que tiene instalado y funcionando en el HONOR. `MainActivity.answer()` generaba el eco explícitamente en la respuesta de emergencia sin conexión; el inicio separaba conversación escrita y entretenimiento en pantallas que pedían elegir actividades. No era un fallo del reconocedor de voz.

## Qué se cambió

- `MainActivity`: un hilo con etiquetas separadas, micrófono, campo de texto con Enviar en el teclado y **AGENDA Y NOTAS**. Los botones de actividades y de búsqueda desaparecen; la configuración familiar se conserva dentro de Agenda y notas.
- `Dialogue`: interpreta intenciones y genera respuestas locales, preguntas o borradores. Mantiene un contexto local acotado, distingue las respuestas de las acciones, y solo produce una orden de guardado después de confirmar un borrador válido. La lista del ejemplo se conserva como «Compras: pan, cigarros, fideos, azúcar». Ante «Mañana tengo control médico», pregunta la hora.
- `AgendaText` y `Reminders`: las citas, notas y listas se consultan en el mismo espacio y desde el chat. Se conserva el archivo `agenda.json` y su estructura, y una nota sin horario no genera una alarma. No se habilitaron recurrencias anuales.
- `Remote`: se conservan servicios, endpoints y credenciales. El ruteo rechaza preguntas de agenda antes del envío, la voz sigue exclusivamente local y una respuesta sin fuentes verificables no se presenta como información confirmada. `Voice.java` y `Vault.java` permanecen byte a byte iguales. La configuración y el historial temporal remoto no se mezclan con el hilo local.

## Pruebas ejecutadas

`bash tests/test-local.sh`: **102 comprobaciones de diálogo y 21 comprobaciones de reglas sin red** aprobadas. Se ejecutaron sobre el código Java que usa la aplicación, con textos sintéticos y agenda de prueba en memoria.

| Caso solicitado | Resultado comprobado en Java |
|---|---|
| Saludo y continuación | Responde «¿Cómo estás?» y sigue el intercambio sin menú. |
| «Es un bonito día» | Responde sobre el día y mantiene el hilo al hablar de un paseo. |
| Cuento y chiste | Empiezan directamente desde el mensaje; «otro» usa el contexto. |
| Compra y recordatorio | Extrae cuatro productos y calcula treinta minutos. |
| Confirmación | Muestra fecha y texto en el turno previo; «sí» produce guardado; «no» cancela. Una hora vencida o una confirmación repetida no guardan. |
| Control médico sin hora | Pregunta la hora y conserva el día al recibirla. Si se dice «a las ocho», pregunta si es mañana o tarde; si falta la fecha, la pregunta. Una hora inválida invalida el resumen anterior. |
| Consulta | Una agenda de prueba devuelve la entrada del día correcto; distingue notas y compras. |
| Dato desconocido o actual | La ruta sin conexión declara la limitación; se probó la decisión, no los proveedores. |
| Evitar eco | Se probó una respuesta generada sin eco y el rechazo de repeticiones literales. |
| Sin internet | Las comprobaciones anteriores se ejecutaron sin llamadas de red. |

Se compiló y firmó el candidato `CHACHI-0.2-prueba.apk` (`app.chachi.companero`, `versionCode=2`) y se verificaron su alineación, firma v3 y coincidencia del certificado con 0.1. SHA-256 de la APK de prueba entregada: `211a7e74eb6e177e4003362e9db1f368a49842f688be0266da64705550ab636e`. Eso no demuestra una instalación real ni que se hayan conservado datos al instalar.

## Validación Android y condiciones pendientes

La prueba de instrumentación de interfaz y almacenamiento está compilada, **pero no se ejecutó**. No había aceleración KVM; el primer arranque del emulador Android 15 fue rechazado y el segundo, forzado por software, no terminó de arrancar en la ventana de prueba. No se llegó a confirmar la instalación de 0.2 ni a abrir su interfaz en Android. Además, los casos de voz de instrumentación inyectan texto: no sustituyen hablar frente al micrófono. **Queda pendiente en el HONOR** verificar la instalación como actualización sobre 0.1 (sin desinstalar), que los datos y la configuración sobrevivan, que el micrófono reconozca los ejemplos, que se use la voz local elegida y que suene el aviso con bloqueo/reinicio. También quedan pendientes una búsqueda con fuentes reales y una conversación con los proveedores efectivamente configurados.

El diálogo sin conexión no es IA general; algunos giros, fechas coloquiales u horas requieren aclaración o el formulario manual. El filtro sobre texto escrito no garantiza reconocer todos los datos personales. Usa datos ficticios primero. Por petición expresa del usuario, se entrega la APK firmada para hacer esas pruebas en el teléfono; sigue **sin validación en Android**. El APK se entrega por separado y no se publica en GitHub.

## Revisión independiente posterior

La revisión de CHACHI 0.1 confirmó la causa explícita del eco en el código y señaló riesgos que no se pueden cerrar con pruebas Java: posible superposición entre la voz de salida y la activación del micrófono, doble lectura con TalkBack, confirmaciones y cancelaciones en pantalla, mensajes remotos demorados y la cancelación efectiva de alarmas al editar o eliminar. También recordó que detener la escucha puede devolver la frase parcial: no significa cancelar y descartar. Son hipótesis o pruebas pendientes, no fallos demostrados en 0.2. El código 0.2 cancela la escucha antes de procesar un texto escrito y usa un control de turno para respuestas remotas, pero esto no verifica la coordinación acústica ni TalkBack en el HONOR.

Tras esta revisión, la lógica de borradores se endureció y probó: una hora entre 1 y 12 sin mañana/tarde pide aclaración, una cita sin fecha pide el día y un cambio a hora inválida invalida la confirmación anterior. No se cambió el motor de voz ni se afirmó que el cruce de audio esté resuelto.

## Cierre: recuentos, certificado y correspondencia con GitHub

Los recuentos eran de revisiones sucesivas, no resultados diferentes de la misma compilación:

| Cifra informada | Composición | Estado |
|---|---|---|
| 100 | 79 de diálogo + 21 de reglas sin red | Corte de avance mientras se implementaba y probaba. |
| 103 | 82 de diálogo + 21 de reglas sin red | Se añadieron tres comprobaciones en el caso de cumpleaños. |
| 123 | 102 de diálogo + 21 de reglas sin red | Revisión final actual: se añadieron 20 comprobaciones de aclaraciones, confirmaciones, cancelación e invalidación del horario anterior. Es el único total que corresponde a esta APK. |

Se volvió a ejecutar `bash tests/test-local.sh` sobre la copia exacta de las fuentes funcionales que se publica, y se recompiló el APK desde esa copia. Las únicas actualizaciones de archivos después de la compilación fueron texto de `README.md` y de este informe. El manifiesto binario y el código compilado (`classes.dex`) coinciden byte por byte con el candidato posterior a la revisión de agenda. El APK completo puede tener un hash distinto entre compilaciones por el empaquetado; usa el hash de **esta** entrega para verificar el archivo recibido. Se verificaron firma v3 y alineación antes de la entrega.

| APK | Paquete y versión interna | SHA-256 del certificado | SHA-256 del archivo |
|---|---|---|---|
| `CHACHI-0.1-prueba.apk` | `app.chachi.companero`, 1 | `874de47959b7dc9003e13c55db6a24f93e1d1b6d90033d810e311673b7268bfe` | `611f495b6a05018b5520ba29e2223827d900bb1fa54df3cb6af1c81469e130e6` |
| `CHACHI-0.2-prueba.apk` | `app.chachi.companero`, 2 | `874de47959b7dc9003e13c55db6a24f93e1d1b6d90033d810e311673b7268bfe` | `211a7e74eb6e177e4003362e9db1f368a49842f688be0266da64705550ab636e` |

Los metadatos de ambas APK cumplen las [condiciones de firma](https://developer.android.com/studio/publish/app-signing) y [versionado](https://developer.android.com/studio/publish/versioning) para actualizar la 0.1 sin desinstalarla. Ambas admiten Android 13 en adelante. Esto no prueba qué versión se instaló en un teléfono concreto, si su política de instalación permite abrir el APK desde Archivos ni que la agenda y configuración sobrevivan realmente: se debe verificar en el HONOR. CHACHI no cambia el nombre ni el formato de la agenda local en esta versión. **Si el instalador no ofrece actualizar, no desinstales CHACHI ni borres sus datos.**

En GitHub la versión nueva se agrega en `CHACHI-0.2/`; el directorio `CHACHI/` y el informe original de 0.1 quedan intactos. La revisión de 0.2 se solicitó por separado: no debe confundirse con el informe de revisión ya completado, que cubría 0.1.
