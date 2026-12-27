# Almacenamiento local real

No hay SQLite, Room, tablas, índices, relaciones ni base remota. `Reminders.file/load/save` usa `AtomicFile` y JSON UTF-8 en `getNoBackupFilesDir()/agenda.json` (orientativamente `/data/user/0/app.chachi.companero/no_backup/agenda.json` en usuario 0; usar API Android, no asumir ruta absoluta). Se lee el arreglo completo, se ordena por fecha y se reescribe de forma atómica al guardar. Una lectura fallida no se reemplaza por un arreglo vacío salvo archivo realmente ausente. No hay esquema versionado ni migración implementada.

| Campo JSON | Tipo y significado |
|---|---|
| `id` | `int`, identificador lógico calculado como mayor ID existente + 1; preservado al editar. Sin restricción de unicidad del motor; IDs podrían reutilizarse tras borrar el mayor. Id de `PendingIntent` y notificación. |
| `titulo` | `String`, texto del registro. Compras reconocidas por prefijo `Compras:` u otros títulos reconocidos al consultar. |
| `fecha` | `long`, epoch en milisegundos; `0` indica registro sin aviso. |

Citas, controles, avisos, cumpleaños y fechas importantes son registros fechados sin categoría formal ni recurrencia. Notas y compras están en el mismo arreglo; compras no es inventario relacional y no tiene estados de comprado. La revisión encamina «qué tengo pendiente» al resumen de compromisos; pendientes no es una entidad con completado, estado ni lista universal. «Próxima cita» filtra títulos por prefijo, puede omitir compromisos redactados de otra manera. Notas recordadas: búsqueda literal normalizada en títulos sin reconstrucción semántica.

`MainActivity.persistItem`, formulario y `remove` crean/editan/borran; confirmación conversacional en `Dialogue`. `Reminders.schedule` usa `AlarmManager`, exacta si se permite, aproximada en caso contrario; `restore` al abrir, reiniciar, actualizar, cambiar reloj/zona o habilitar alarmas. Si faltan notificaciones no aparece el aviso; un guardado correcto no demuestra entrega puntual. Un cambio de huso no reinterpreta epoch como hora civil nueva.

Preferencias privadas `conversacion_online`: proveedor preferido, pausado/habilitado y declaración Groq Free. `secretos`: valores cifrados de claves, no credenciales en texto claro en almacenamiento. Clave maestra en AndroidKeyStore. `chachi-voz/` bajo no-backup guarda modelo, no grabaciones. Chat/drafts/última respuesta solo RAM. `allowBackup=false`; no hay exportación/importación, restauración en otro dispositivo ni sincronización. `AtomicFile` ayuda contra escrituras incompletas, no es copia de seguridad. Algunos mecanismos de transferencia fabricante requieren validación aparte. No desinstalar, no borrar datos ni migrar durante pruebas; actualizar con mismo paquete, misma firma y código superior cuando haya una nueva entrega aprobada.
