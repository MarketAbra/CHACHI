# Hoja de ruta y riesgos

| Prioridad | Trabajo | Dificultad / dependencia y criterio |
|---|---|---|
| P0 | Voz local con Internet | Alta. Prototipo con voz latina instalada y motor dentro de frontera controlada, validar ausencia de salida de red y rendimiento. **Automática**, no avión ni otro botón. Conservar fallback de texto/voz offline. |
| P0 | Proteger agenda antes de distribuir | Media. Verificar ruta de actualización y alarmas, notificaciones, historial y giro Samsung; luego HONOR. Custodia segura de firma por el propietario; evaluar exportación local optativa protegida (sin automatizar ni migrar). |
| P1 | Tiempo de hoy y mañana | Media. Acordar localidad pública y uso no comercial, adaptador Open-Meteo, fecha/zona/fuente y consentimiento exacto, caché y fallback honesto. |
| P1 | Colo Colo y noticias | Media/alta. Validar plan Free y temporada/torneos en fuente real, acordar medios y licencias. No pagar automáticamente. Separar datos verificables de generación. |
| P1 | Mejorar conversación e historias | Media. Medir historias (local tiene dos cuentos cortos, ajuste remoto pide brevedad). Acordar duración, prueba de voz segmentada mayor a 45 s; no mandar historial ni elevar cuotas a ciegas. Mostrar cancelación/carga y simplificar teclado para adulto mayor. |
| P1 | Intenciones y rotación | Media. Ampliar pruebas de «anota que tengo médico el lunes» y del diálogo de cumpleaños; probar físicamente «qué tengo pendiente»; no garantizar variantes libres ni recurrencia. Probar giro durante confirmación, escucha y respuesta. Si se conserva relectura en recreaciones, mantener RAM, no historial. No modificar esquema sin decisión. |
| P2 | «¡Chachi!» con app abierta | Media/alta. Detector local pequeño y optativo, con métricas de consumo/falsos positivos, coordinar TTS. Segundo plano en fase separada solo si permisos, batería y privacidad lo justifican. |
| P2 | Resiliencia y accesibilidad | Media. Afinar avisos de cuota, gestionar fallos JSON/timeout, TalkBack, texto grande y alto contraste, visibilidad de notificaciones y del inglés de plataforma. Diferenciar filtros de seguridad de intención normal. |

Riesgos transversales: voz/captura distintas por fabricante; límites y modelos externos cambian; texto privado no detectable por regex; OpenRouter tiene operadores internos; el teléfono sin exportación propia puede perder datos al desinstalar o averiarse; sin firma original no hay actualización in situ; notificaciones aproximadas con permisos restringidos. Ver [seguridad](SEGURIDAD_Y_PRIVACIDAD.md) y [pruebas](PRUEBAS_Y_CALIDAD.md).
