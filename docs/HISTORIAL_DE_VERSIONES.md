# Historial y preservación

| Versión | Evidencia / cambio |
|---|---|
| 0.1 | Carpeta [`CHACHI`](../CHACHI). Etapa local, prueba física inicial HONOR; diagnóstico TTS local `es-US` audible, no extrapolar a versiones actuales. |
| 0.2 | [`CHACHI-0.2`](../CHACHI-0.2), revisión automatizada detectó paso de día incorrecto, negativa que seguía confirmable y privacidad de derivación. |
| 0.2.1 | [`CHACHI-0.2.1`](../CHACHI-0.2.1), retiró red entonces y corrigió confirmaciones, fechas y privacidad. |
| 0.2.2 | [`CHACHI-0.2.2`](../CHACHI-0.2.2), corrigió fallo de inicio por flag de regex de Java incompatible; propietario confirmó inicio en Samsung. Diagnóstico Vosk independiente conservado. |
| 0.3.0 | Vosk integrado, pitido y compatibilidad arm64; usuario reportó transcripción local y problemas TTS, clasificación de compras y giro. Código 5. |
| 0.3.1 | Selección Android TTS latina, cambios en parsing y estado al girar; pruebas host, no certificado físico de cada ajuste. Código 6. |
| 0.3.2 | IA Groq opcional en pantalla separada, confirmación, Vault y lectura manual aislada. Código 7. |
| 0.3.3 | Control local en conversación principal, ajustes separados y OpenRouter de respaldo; código 8. Baseline exacta [6ff8308](https://github.com/MarketAbra/CHACHI/commit/6ff83084a3975edef9484f674944c1f2ba04a2a5), hija de [d848716](https://github.com/MarketAbra/CHACHI/commit/d84871607a853fc7af65a740bca6b8d6923a80ed). APK histórica intacta. |
| Auditoría | Fuentes posteriores a 0.3.3: omitir vocativo para clasificación y no ofrecer consulta externa en categorías actuales reconocidas; «qué tengo pendiente» se resuelve como agenda local; sin nueva APK, versión, migración, dependencias ni cambios de proveedor. |

`CHACHI-0.3.3/INFORME-HISTORICO-*.md` documentan pasos anteriores. Las versiones son snapshots históricos, no módulos a compilar juntos. El ZIP original 0.3.3 contiene 68 archivos y SHA-256 `47d78ac42d404ec9c6fda81008e72976f716b2f3c767c37a80672d44099c45b5`; se verificaron los 68 contra GitHub byte a byte. Fuentes completas resguardadas a partir de los ZIP de entrega (sin APK ni dependencias binarias):

- [0.3.0](../CHACHI-0.3.0/): 45 archivos. SHA-256 ZIP de entrega: `6c0e7ad4d06acd100cb8d8795df3d3d83854835a6d1565af3a77b66edfe5792d`.
- [0.3.1](../CHACHI-0.3.1/): 50 archivos. SHA-256 ZIP de entrega: `f2dce66a28d936d702ab5e57357903efeaf9a5864d6b05ff23b29899e8ab52c0`.
- [0.3.2](../CHACHI-0.3.2/): 59 archivos. SHA-256 ZIP de entrega: `017d57a108218e4e54dfb6bc8f469367fb2cbd4d5181a530e92593134626d81b`.
