# CHACHI

Compañera Android de voz en español para una persona mayor: una conversación principal, **Hablar** y **AGENDA Y NOTAS**. Puede conversar de forma sencilla, contar cuentos breves, guardar información local y consultar IA opcional sobre temas públicos. No es hoy un asistente con búsqueda en vivo, escucha permanente ni memoria conversacional persistente.

**APK ya entregada:** 0.3.3-prueba, `app.chachi.companero`, código 8, Android 13+ (API 33), ARM64. Origen exacto: [respaldo 0.3.3, commit 6ff8308](https://github.com/MarketAbra/CHACHI/commit/6ff83084a3975edef9484f674944c1f2ba04a2a5). **El código actual contiene ajustes de auditoría, no una APK nueva.** No reutilizar el código 8 para una futura distribución. Nunca desinstalar una instalación con datos para forzar una actualización.

| Área | Estado |
|---|---|
| Agenda, notas y compras | Locales; funcionamiento informado por el propietario; conservar datos y confirmación antes de guardar. |
| Groq / OpenRouter | Texto público, permiso por consulta, sin historial ni audio, máximo dos intentos en total. |
| Voz | Dictado Vosk integrado; Android dedicado solo bajo aislamiento. TTS latino con restricción de modo avión; falta voz automática con red. |
| Datos actuales | No hay fuentes de clima, resultados ni noticias; la IA no sustituye esas fuentes. |
| Compatibilidad | Samsung SM-A127M/Android 13 para validar primero. HONOR X5c Plus/Android 15 para validar después. |

**Para continuar:** [guía maestra](docs/CONTINUIDAD_PARA_OTRO_AGENTE.md) · [arquitectura y diagrama](docs/ARQUITECTURA.md) · [evidencias](docs/PRUEBAS_Y_CALIDAD.md) · [hoja de ruta](docs/PENDIENTES_Y_HOJA_DE_RUTA.md). Las versiones históricas publicadas permanecen en sus carpetas. No hay Firebase, Supabase, backend propio ni suscripción obligatoria. Nunca se guardan aquí claves, APK firmadas ni archivos privados del teléfono.
