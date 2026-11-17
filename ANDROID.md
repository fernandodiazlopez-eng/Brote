# Upgrade 1.1.1 — ajustes de interfaz y permisos

## Actualizar en el móvil

Abre `Upgrade-Android-v1.1.1.apk` y pulsa **Actualizar**. No hace falta desinstalar la versión anterior. Se mantienen el identificador de aplicación y la firma de desarrollo para conservar tu progreso.

## Cambios

- Se desactivan las barras de desplazamiento vertical y horizontal de la WebView nativa. La web también oculta las barras de todos sus contenedores sin reservar espacio a la derecha. El desplazamiento táctil se conserva.
- La respuesta a los permisos se comunica directamente desde Android. Rechazar notificaciones o pasos completa la solicitud sin esperar un minuto ni bloquear la app hasta que termine una lectura de salud. Todos esos permisos siguen siendo opcionales.
- Se ha eliminado el panel independiente de salud de Estadísticas. El carrusel original conserva su diseño, tamaño, tipografía, flechas y selección de días.
- **Pasos semanales** usa los pasos sincronizados y la distancia de salud cuando está disponible. Si no existe una distancia compartida, mantiene la estimación anterior basada en pasos.
- Se añade una vista **Actividad semanal** dentro del mismo carrusel. Muestra calorías activas y, cuando estén disponibles, minutos de entrenamiento. No se sustituyen por calorías totales, que incluyen el metabolismo basal. Las mediciones ausentes aparecen con un guion.
- Siguen las vistas de grupos musculares, experiencia diaria y progresión. El historial de salud ya guardado se conserva, aunque ya no se muestre en un panel aparte.

## Permisos y conexión

Puedes usar Upgrade rechazando ambos permisos. Sin permiso de salud no se leen nuevos pasos ni calorías; puedes seguir usando rutinas, progreso manual y temporizador. Sin permiso de notificaciones Android limita lo que puede mostrarse en su barra, pero Upgrade no bloquea la navegación ni obliga a concederlo.

La conexión de salud permanece en Ajustes → Conexiones → Salud y actividad. Puedes permitir únicamente los datos que quieras. Para ver actividad en kcal, tu fuente de salud debe compartir **calorías activas** con Health Connect. El móvil no necesariamente registra todas las mediciones por sí solo.

## Código

El ZIP incluye el proyecto y la interfaz Android compilada. No incluye claves privadas, cachés ni dependencias instaladas. Para editar la web: `pnpm install --frozen-lockfile`, `pnpm lint`, `pnpm android:assets`. Para compilar Android: abrir `android-export` en Android Studio o ejecutar `gradlew.bat assembleDebug`. La compilación usa SDK 37 y admite Android 9 o posterior.

Consulta `VALIDACION-v1.1.1.md` para el resultado de las pruebas.
