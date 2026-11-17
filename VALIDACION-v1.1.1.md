# Validaci?n de Upgrade 1.1.1

- TypeScript: sin errores.
- Compilaci?n web PWA y compilaci?n Android: correctas.
- Android Lint: finalizado sin errores.
- Pruebas TypeScript: 9 aprobadas, incluidas cuatro que comprueban rechazo inmediato de notificaciones y salud, filtrado de respuestas y salida sin bloqueo cuando el di?logo nativo no est? disponible.
- Pruebas Android en emulador API 37: 12 aprobadas. Incluyen visualizaci?n de pasos y actividad en el carrusel original, valores de kcal/minutos, ausencia del panel independiente, ancho del documento sin desbordamiento y barras nativas desactivadas. Se mantienen las pruebas de salud, reproducci?n multimedia, baile y temporizador.
- Inspecci?n visual: realizada en la WebView con datos sint?ticos, con la vista compacta Actividad semanal seleccionada.
- ZIP de c?digo y APK: integridad comprobada.

La reproducci?n de los di?logos de permisos reales y la apariencia en el Pixel deben confirmarse al instalar esta actualizaci?n. Los rechazos se prueban con eventos equivalentes a los que emiten los callbacks nativos; no se han concedido ni revocado permisos en el m?vil del usuario.

El historial local se conserva. Se mantiene el identificador y firma de desarrollo para actualizar la aplicaci?n instalada sin desinstalarla. No se ha publicado ni enviado c?digo al repositorio remoto.

SHA-256 de la APK:

`2ce17f869278d808da9036a97741bc1e5cd3e43718cd9df73af2e063a4c18e4a`
