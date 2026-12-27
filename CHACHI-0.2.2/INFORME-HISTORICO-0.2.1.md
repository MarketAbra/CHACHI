# Informe de CHACHI 0.2.1 — corrección de privacidad, confirmaciones y fechas

## Base y alcance

Se corrigió [CHACHI 0.2, commit b34d501](https://github.com/MarketAbra/CHACHI/tree/b34d501da1c5636a10873fca9cbed6d454bf0c14/CHACHI-0.2). La revisión independiente de 0.2 mostró que una frase médica podía pasar el filtro y dirigirse a un proveedor, una negativa podía dejar un borrador pendiente y «en la mañana» podía reemplazar incorrectamente el día acordado. También se reportó que consultar citas devolvía reuniones. No se abrió una nueva revisión independiente. No se añadieron funciones ni se activaron servicios de pago.

## Privacidad: arquitectura y evidencia

| Datos | Ruta en esta compilación |
|---|---|
| Texto escrito, transcripción, agenda, compras y borradores | `MainActivity` → `Dialogue` → respuesta local o lectura/guardado en `Reminders`. No hay cliente remoto ni envío de historial. |
| Groq, OpenRouter y Tavily | Deshabilitados en esta compilación, incluso las pruebas de conexión. No se usa ni se borra la configuración anterior. |
| Voz | Se invocan el reconocedor local de Android y una voz TTS declarada local, comprobando modo avión sin Wi-Fi/red detectada antes de iniciarlos. La aplicación no graba ni sube audio. |
| Avisos | Android muestra notificaciones locales; el contenido podría mostrarse en pantalla bloqueada según los ajustes del teléfono. |

La app no declara permiso `INTERNET` en el manifiesto fuente **ni en el binario firmado**. El cliente de proveedores fue retirado; el escaneo del DEX confirmó que no contiene las referencias de transporte examinadas. La separación no depende de filtros de palabras ni de la configuración previa. Las cinco verificaciones estáticas se pueden repetir con `tests/test-egress.sh`. La evidencia corresponde al código y a los permisos del APK, **no** a una captura de tráfico en el HONOR. No permite afirmar qué hace el teclado u otros servicios Android con sus propios permisos. Mantener el equipo en modo avión sin Wi-Fi durante las pruebas de privacidad.

## Resultados ejecutados

- **214 comprobaciones JVM aprobadas sin red:** 21 del conjunto de reglas original (algunas corresponden al diseño anterior, no a un cliente activo), 103 de regresión de diálogo y 90 específicas del parche.
- Confirmaciones negativas: variantes de «No», «No quiero», «No quiero guardarlo», «Cancela», «Mejor no», «Descártalo» y respuestas mixtas; ningún «sí» posterior recupera un borrador cancelado. Se probó una nueva solicitud más confirmación inequívoca.
- Fechas: «hoy a las ocho» seguido de «en la mañana», «de la mañana», «por la mañana», «a la mañana» y «AM» mantiene el día. Se probaron aclaraciones en varios turnos, fecha sin hora, hora sin fecha, cambio de día, día no inferido después de error y alternativas ambiguas de fechas, horas y plazos.
- Citas: una consulta por citas de hoy solo devuelve títulos encuadrados como citas para ese día y excluye reuniones, controles y recordatorios, incluida una reunión cuyo título menciona una cita; no se migró el esquema anterior ni se inventa una categoría para títulos genéricos.
- **5 comprobaciones estáticas de privacidad aprobadas** sobre fuente y APK; no se cuentan dentro de las 214 de Java. También se verificaron firma v3, alineación y metadatos. Se compiló el APK de instrumentación, pero no se ejecutó.

## Firma, archivo y pruebas de Android pendientes

Paquete `app.chachi.companero`, `versionCode` 3 (0.1: 1; 0.2: 2). Certificado SHA-256 **idéntico en las tres APK**:

`874de47959b7dc9003e13c55db6a24f93e1d1b6d90033d810e311673b7268bfe`

SHA-256 del archivo firmado `CHACHI-0.2.1-prueba.apk`:

`9bbf91aa77dd6fe4c4359b49110ab869c59dbc300c5303d633bb99f273a52bee`

Las tres APK tienen el mismo paquete y la nueva lleva un número de versión mayor. `Reminders.java` y `Vault.java` no cambiaron respecto de 0.2; no se introdujo una migración. La actualización debería conservar la agenda, pero aún **no se probó** instalar sobre 0.1/0.2 en el teléfono. Tampoco se ejecutaron pruebas de interfaz Android, dictado acústico, voz y TalkBack, recepción o cancelación de avisos con pantalla bloqueada o reinicio, ni captura de tráfico. No se validó la app en el HONOR y no se hicieron llamadas de prueba a proveedores porque esta versión no las permite.
