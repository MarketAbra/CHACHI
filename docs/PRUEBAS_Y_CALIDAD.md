# Calidad y evidencias por versión

Las etiquetas separan el grado de evidencia para una afirmación concreta. Una prueba en un diagnóstico o versión anterior no se extrapola a la APK actual.

| Función / afirmación | Categoría | Evidencia |
|---|---|---|
| Agenda/notas/compras y persistencia local | PROBADA FÍSICAMENTE EN TELÉFONO | Informe del propietario en versión anterior y funcionamiento actual reportado; no ensayo físico reproducido en esta auditoría. |
| Micrófono, transcripción y pitido integrados | PROBADA FÍSICAMENTE EN TELÉFONO | Propietario los observó en CHACHI anterior; no implica que toda ruta y combinación de red de 0.3.3 estén comprobadas. |
| Diagnóstico Vosk español en Samsung sin red | PROBADA FÍSICAMENTE EN TELÉFONO | App independiente: seis frases, arranque 1,73 s, final 0,17 s, PSS 134–141 MB reportado. No datos de consumo de CHACHI actual. |
| SDK, permisos y flujo de concurrencia | IMPLEMENTADA Y VERIFICADA EN CÓDIGO | Manifiesto, `SpeechInput`, `LocalTts`, `ProviderChain`, `MainActivity`; APK inspeccionada separadamente. |
| Fechas, confirmación, filtros, Vosk selector, JSON y respaldo | PROBADA EN PRUEBAS AUTOMATIZADAS | Casos de host, fallback con dobles; no prueban OEM ni red autenticada. |
| Vosk ya dentro de la 0.3.3, alta segura y fallback en los dos teléfonos | IMPLEMENTADA PERO NO PROBADA FÍSICAMENTE | Integración en la APK; sin prueba física independiente de ambos equipos/escenarios. El dueño sí informa claves configuradas e historias. |
| TTS de respuesta externa | PARCIALMENTE IMPLEMENTADA | Texto y llamada a TTS, pero no suena con red por compuerta; propietario confirma el aviso. Lectura manual offline es provisional. |
| Conversación natural/contexto | PARCIALMENTE IMPLEMENTADA | Reglas/frases y contexto RAM; no continuidad externa ni conservación tras muerte de proceso. |
| Datos de hoy, noticias y fútbol con fuente; «¡Chachi!» sin tocar | NO IMPLEMENTADA | Sin adaptadores de fuentes ni detector acústico. |
| Localidad y finalidad de uso; feeds/temporadas/voz de reemplazo | PENDIENTE DE DECISIÓN | Elegir localidad pública, licencia/voz latinoamericana, alcance deportivo y fuentes. |

## Ejecutado en esta auditoría

**372 comprobaciones JVM + 8 casos ICU4C** (16 expresiones compiladas): 32 política IA, 52 controlador, 21 reglas de red, 103 diálogo, 90 parche anterior, 40 del 0.3.1, 5 arranque regex, 20 flujo voz, 9 archivos de modelo. Base histórica 0.3.3: 350 JVM + 8 ICU4C; la revisión añade 22 comprobaciones netas. Prueba nueva «Dime el último partido de Colo Colo» falló en la primera implementación que solo contemplaba `SEARCH`; se corrigió para rutas externas y se rerun completo en verde. Pruebas nuevas cubren pendientes privados, clasificación con vocativo y no enviar patrones de actuales aunque haya proveedor; un cuento ficticio con tema de fútbol sigue habilitable. No certificar cobertura universal.

Se compiló fuente candidata con `javac --release 11`, DEX con `d8 --min-api 33` y fuente Java de instrumentación contra SDK 35; no se empaquetó APK candidata. `test-egress.sh` volvió a verificar fuente y la **APK 0.3.3 ya entregada**, no un binario de la revisión. Firma v3, mismo certificado, paquete/código 8, tamaño 50.251.176 bytes, SHA-256 `502778902080680cd57a86e5148904109db0ae75a387959bd5315d459a29ff3a`; modelo y ELF/APK de 16 KB verificados. ADB no mostró dispositivos. Sin ensayo físico ni autenticado propio, sin simulación de una instalación. Registros en `docs/evidencia/`.

## Siguiente matriz de aceptación (Samsung primero)

1. Instalar por **Actualizar**, sin desinstalar. Antes y después verificar con entradas ficticias agenda, notas y compras; cancelar borrador con «no» y confirmar otro. Programar un aviso a pocos minutos, comprobar notificación, reinicio y precisión con permiso concedido/denegado.
2. Voz sin red: espera → pitido → habla → texto, cancelar antes/durante y girar durante captura y después de resultado. Con red: Vosk, cancelar consulta antes de enviar; confirmar solo texto ficticio y comparar destinos/resultados. Rotar en inicio, permiso, vista previa y respuesta externa; probar salir/volver. No asumir que el proceso mantiene sesión.
3. Groq y OpenRouter configurados por separado; probar cada uno como único proveedor y tomar notas sin claves, luego simular cuota con adaptadores de prueba locales en lugar de agotar créditos; dar respaldo autenticado por probado solo si se observa el caso real. TTS: voz latinoamericana, volumen y error sin voz instalada. Para futuro motor: exige playback automático con red y prueba de que el sintetizador no transmite.
4. Samsung A12: TalkBack, escala de texto máxima, horizontal, batería y tamaño de modelo; después HONOR Android 15/MagicOS 9 sin tocar instalación que usa el padre hasta aprobar. Medir tiempos arranque/voz, PSS, CPU y temperatura con 10 turnos.

### Sondeo comparativo de frases (JVM, sin voz ni red)

En la fuente exacta de la 0.3.3, con proveedor disponible simulado, «Chachi, cuéntame un cuento» ofrecía consultar fuera, «Chachi, ¿qué tengo mañana?» no alcanzaba el resumen local y «¿Qué tengo pendiente?» ofrecía envío. El código de auditoría clasifica el primer caso como cuento local, el segundo y los pendientes como agenda; estos últimos se bloquean también en el filtro remoto. «Anota que tengo médico el lunes» sigue sin preparar el borrador en esa redacción; no se amplió el parser de guardado en esta auditoría. «Recuérdame el cumpleaños de Luis» solicita fecha y hora, no presupone la fecha ni crea recurrencias. «Agrega zanahorias a la lista de compras» abre confirmación, y «¿Cuándo es mi próxima cita?» llega a la agenda en ambas fuentes. Esto no sustituye la prueba física.
