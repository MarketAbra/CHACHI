# Diagnóstico Vosk ES — prueba sin USB en el Samsung

## Instalar sin tocar CHACHI

1. Abre esta conversación desde el **Samsung** y descarga `Diagnostico-Vosk-ES-1.0-prueba.apk`. No instales nada en el HONOR en esta etapa. Si puedes, deja **200 MB libres** para la descarga, la instalación y la preparación del modelo.
2. Abre la APK desde **Archivos → Descargas**. El instalador debe decir **Diagnóstico Vosk ES → Instalar**, no «Actualizar CHACHI». Si el teléfono pide autorizar instalaciones de esa fuente, concede el permiso solo a la app desde la que abres la APK y vuelve al instalador. Puedes quitar ese permiso después. Si Android bloquea la instalación o no muestra el nombre esperado, detente; **no desinstales CHACHI ni desactives otras protecciones**.
3. Abre **Diagnóstico Vosk ES**. Anota la línea **ABI** y **Página**. Si no se instala, anota el texto exacto del error: la APK es solo `arm64-v8a` y no se conoce todavía la ABI admitida por este Samsung.
4. Activa **modo avión** y confirma que Wi-Fi y Bluetooth estén apagados. Pulsa **Iniciar escucha** y acepta el permiso del micrófono «Mientras se usa la app». En la primera prueba la app verifica y extrae el modelo local; espera **«Te escucho…»**.
5. Di una sola frase. Espera más o menos un segundo después de la última palabra y pulsa **Detener escucha**. No es necesario teclear ni dictar con Gboard. El texto final aparece debajo del estado. La escucha se cierra automáticamente a los 25 segundos si no pulsas Detener. Cada prueba empieza con **Iniciar escucha** y reemplaza el resultado anterior; al salir, se descarta.

## Guion: 20 frases ficticias

| N.º | Frase para leer en voz alta | Qué revisar |
|---:|---|---|
| 1 | Hola, ¿cómo estás? | «hola», «cómo estás» |
| 2 | Hoy amaneció nublado, pero hace calor. | «nublado», «calor» |
| 3 | Cuéntame una historia sobre un perro. | «historia», «perro» |
| 4 | Voy a comprar pan, manzanas y leche. | Los tres productos |
| 5 | Camila Rojas llamó el lunes. | Nombre y lunes |
| 6 | Mañana viene Tomás Núñez. | Nombre y mañana |
| 7 | Beatriz Silva vive cerca de la plaza. | Nombre y plaza |
| 8 | Martín Paredes trajo una caja azul. | Nombre y azul |
| 9 | Anota para el quince de enero. | 15 de enero |
| 10 | La visita será el veintitrés de marzo. | 23 de marzo |
| 11 | El cumpleaños es el doce de octubre. | 12 de octubre |
| 12 | Pasado mañana a las ocho de la mañana. | Pasado mañana, 08:00 |
| 13 | Hoy a las ocho de la tarde. | Hoy, 20:00; no confundir con la anterior |
| 14 | El tren sale a las diecisiete treinta. | 17:30 |
| 15 | Recuérdame regar las plantas en veinte minutos. | Regar y 20 minutos |
| 16 | La reunión es a las dos y cuarto. | Dos y cuarto; sin inferir AM/PM |
| 17 | Tengo una cita el jueves al mediodía. | Jueves y mediodía |
| 18 | Quiero dos kilos de papas y medio kilo de arroz. | Cantidades y productos |
| 19 | No quiero guardarlo. | Debe aparecer «no» |
| 20 | Cancela el aviso de la tarde. | «cancela», «aviso», «tarde» |

**Cómo anotar:** marca ✓ si los datos clave se conservaron, ~ si se entendió la idea pero cambió un dato y ✗ si faltó la frase o salió otra. Mayúsculas, puntuación y escribir «15» en vez de «quince» no son errores. Si cambia un nombre, día u hora, no lo cuentes como acierto. Estas frases no crean entradas: el diagnóstico no tiene agenda y no se vincula a CHACHI.

**Latencia y memoria:** la pantalla muestra **Inicio a micrófono listo** y **Detener a texto final**. Anota la primera prueba por separado (preparación del modelo) y la mediana aproximada de cinco pruebas posteriores para cada tiempo. La segunda métrica empieza al tocar Detener, no al pronunciar la última palabra; el tiempo total percibido incluye también la pausa antes del toque. La app muestra el PSS inicial y el máximo muestreado durante la sesión (memoria del proceso, no el total del teléfono), y el estado térmico que informa Android, no grados. Cada sesión libera el motor, así que una prueba posterior no presupone que el modelo siga cargado.

**Estabilidad y funcionamiento sin red:** mantén el modo avión durante todo el guion. Si tienes tiempo, repite frases durante diez minutos, prueba tres ciclos de iniciar/detener y sal una vez a la pantalla de inicio mientras el micrófono está escuchando. Al volver, el micrófono no debe quedar activo ni reaparecer el texto anterior. Si hay errores, apunta pantalla, duración y número de frase, sin usar palabras personales. Un resultado transcrito en modo avión confirma esa prueba sin conexión; no es una validación de rendimiento para todas las condiciones ni para el HONOR.
