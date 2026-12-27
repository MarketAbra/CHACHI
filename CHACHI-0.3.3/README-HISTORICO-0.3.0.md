# CHACHI 0.3.0 — Actualización de prueba (Samsung primero)

APK ARM64 con Vosk español integrado y aviso sonoro de escucha. Sin permiso INTERNET. **No usar todavía como único aviso para citas o medicamentos.** El HONOR no se debe tocar hasta aprobar la prueba del Samsung.

## Descargar y actualizar sin USB

1. Antes de actualizar, abre **AGENDA Y NOTAS** en CHACHI 0.2.2. Comprueba alguna nota o cita ficticia existente. Si hay recordatorios importantes, anótalos aparte; no envíes capturas de datos privados.
2. Descarga `CHACHI-0.3.0-prueba.apk` **desde el Samsung**, abre **Archivos → Descargas** y selecciona **Actualizar**. Si el sistema pide permiso para instalar desde esa fuente, concédelo solo para la app que abrió el archivo y revócalo al terminar si quieres. Si no aparece **Actualizar** o da un error, **no desinstales CHACHI ni borres sus datos**. Deja alrededor de **200 MB libres** para la descarga y preparación inicial del modelo.
3. Abre CHACHI y entra primero en **AGENDA Y NOTAS**. Verifica que conservan el texto, la fecha y la hora de las entradas que viste antes. No hace falta crear datos reales.
4. Activa **modo avión**, apaga Wi‑Fi y sube un poco el **volumen multimedia**. Pulsa **Hablar**: espera «Preparando micrófono…», el pitido y «Te escucho…». La primera vez puede tardar por la extracción local de Vosk. Di una frase ficticia y pulsa **Detener escucha**. Comprueba que aparece la transcripción y que el pitido no añade palabras. Para probar una respuesta prevista puedes decir «Cuéntame un cuento»; la frase compuesta «Hola, ¿cómo estás?» puede transcribirse bien pero seguir sin respuesta de conversación predeterminada en CHACHI.
5. Prueba detener durante la preparación, repetir la escucha y salir mientras está activa. No debe emitir otro pitido ni agregar texto después de salir. Opcionalmente prepara un recordatorio ficticio, di **«No quiero guardarlo»** y luego **«Sí»**: no debe aparecer en la agenda. Si hay un fallo, anota el estado mostrado y el paso exacto, sin contenido personal.

## Fuentes y verificación

`build.sh`: JDK 17, Android SDK 35, Build Tools 35, Python 3, curl y unzip. Las dependencias de voz se verifican contra `dependencies.tsv` y el almacén de firma original se carga fuera del proyecto. No se incluyen claves, contraseña, APK ni binarios en el ZIP de fuentes. `INFORME-0.3.0.md` contiene resultados, limitaciones y huellas. Los archivos `*-HISTORICO-0.2.2.md` describen la versión anterior.
