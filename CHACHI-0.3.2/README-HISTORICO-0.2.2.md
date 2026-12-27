# CHACHI 0.2.2 — Corrección de arranque en Android 13

**APK firmada de prueba, pendiente de validación en Android y en el HONOR.** Esta actualización conserva el mismo paquete, el formato de la agenda y el certificado de 0.1/0.2. No desinstales la versión anterior para actualizar. Si Android no ofrece **Actualizar** o da un error, detente sin borrar datos. Android 13 en adelante.

## Parche de arranque 0.2.2

En `Dialogue.java`, líneas 18 y 19, se retiró únicamente `Pattern.UNICODE_CHARACTER_CLASS` de las declaraciones `APPOINT` y `EVENT`. Los patrones y su lógica permanecen iguales; Android usa clases Unicode por defecto. Consulta `INFORME-0.2.2.md` para las pruebas, huellas y límites del parche.

## Comportamiento conservado de 0.2.1

- **Solo local.** Esta compilación no declara `INTERNET` ni incluye el cliente de Groq, OpenRouter o Tavily. No se pueden activar consultas ni probar conexiones. La configuración de proveedores de instalaciones previas no se modifica ni se usa. No se añaden funciones, cuentas ni servicios de pago.
- **Agenda y notas.** La escritura y el dictado llegan a la misma lógica local. «No», «No quiero guardarlo», «Cancela», «Mejor no» y variantes descartan el borrador. Un «sí» posterior no lo reactiva; hace falta una nueva solicitud y confirmar su resumen. Ante una respuesta que no reconoce como confirmación, fecha u hora válida, descarta el borrador para evitar un guardado accidental.
- **Fechas y horas.** «En la mañana» aclara la hora sin elegir otro día. Si cambias el día sin indicar una nueva hora, vuelve a preguntarla. Si el texto contiene una fecha u hora inadmisible o dos alternativas reconocidas, no elige por ti y pide el dato de nuevo. Un resumen nuevo es necesario antes de guardar.
- **Consultas de citas.** Los registros anteriores no tienen un campo de categoría. Una pregunta específica por citas incluye los títulos identificables (por ejemplo, «Cita dentista») y no una reunión solo porque su título mencione una cita. Para ver títulos que no empiezan con una categoría reconocible, consulta **Agenda y notas** o pregunta por los compromisos del día.

## Primera prueba en el HONOR

1. Si tienes datos importantes, anota aparte los recordatorios de los que dependas. Abre el APK desde **Archivos** y selecciona **Actualizar**, no desinstales. Verifica que las entradas anteriores siguen visibles.
2. Activa modo avión y apaga el Wi-Fi. **Hablar** y la lectura en voz alta requieren ese modo; puedes escribir sin él, pero para una prueba de privacidad mantén el teléfono sin red, incluido cualquier teclado o servicio del sistema. Con **Enviar** en el teclado se envía el texto *a CHACHI*, no a un proveedor. La prueba no audita tu teclado ni otros servicios externos.
3. Usa únicamente ejemplos ficticios. Si aún no son las 08:00, di «Hoy tengo una cita a las ocho» y después «en la mañana»: comprueba que muestra hoy. Si las 08:00 ya pasaron, no debería proponer mañana; prueba una hora futura del mismo día. Di «No quiero guardarlo» y luego «Sí»: no debería aparecer ninguna cita nueva.
4. Crea y confirma solo un aviso ficticio, comprueba la pantalla bloqueada y que preguntar por citas no mezcle reuniones. De momento no uses la app como único aviso de medicamentos o citas reales.

## Compilar y comprobar

JDK 17, Android SDK 35 y Build Tools 35. `bash tests/test-local.sh` no requiere Android ni red. `bash build.sh` firma con la clave provista fuera del proyecto; el almacén privado y su contraseña no se incluyen. `bash tests/test-egress.sh /ruta/absoluta/CHACHI-0.2.1-prueba.apk` comprueba el manifiesto, el código y el DEX. `bash tests/emulator/build-test.sh` compila instrumentación; la voz se simula con texto en esa prueba. `bash tests/test-regex-startup.sh` verifica inicialización en JVM; con `--icu` usa Python 3 e ICU4C del sistema para comprobar los patrones en el host. No son dependencias del APK. Ver `INFORME-0.2.2.md`.
