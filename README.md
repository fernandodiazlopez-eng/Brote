# Upgrade Fitness para Android

Upgrade Fitness es una app para registrar entrenamientos de fuerza y seguir tu progreso. Permite crear rutinas, anotar series y repeticiones, usar un temporizador de descanso y consultar la actividad semanal. La lectura de Health Connect es opcional.

**Android 9 o posterior · Versión 1.1.5**

[Compilar la APK](#compilar-la-apk) · [Cambios y permisos](ANDROID.md) · [Reportar un fallo](https://github.com/fernandodiazlopez-eng/Brote/issues/new)

**English.** Upgrade Fitness is a workout tracker for Android and the web. Log sets and reps, track progress, use a rest timer and optionally read activity data from Android Health Connect.

## Compilar la APK

Para compilar, instala JDK 21, Node.js 24, pnpm 11 y el SDK de Android 37. Configura `ANDROID_HOME` o abre `android-export` con Android Studio.

```text
pnpm install --frozen-lockfile
pnpm android:assets
cd android-export
```

Ejecuta `gradlew.bat :app:assembleDebug` en Windows o `./gradlew :app:assembleDebug` en macOS y Linux. La APK de pruebas queda en `android-export/app/build/outputs/apk/debug/app-debug.apk`.

Los avisos de inactividad empiezan al superar cuatro días desde la última rutina. Se repiten cada 24 horas, cada 12 tras una semana y cada 8 tras dos semanas hasta que registres otra rutina. Android programa avisos del sistema. La versión web muestra el recordatorio dentro de Upgrade mientras está abierto.

Consulta [ANDROID.md](ANDROID.md) para ver cómo funcionan los permisos.

## Capturas

<img width="465" height="812" alt="image" src="https://github.com/user-attachments/assets/88b34dce-92f1-470c-ac78-134eea9cb1e9" />
<img width="458" height="828" alt="image" src="https://github.com/user-attachments/assets/e9138b06-9315-4f22-a840-12a949d81763" />
<img width="447" height="788" alt="image" src="https://github.com/user-attachments/assets/716e1df3-2b66-4262-af1f-ab9a3a8e5b6b" />
<img width="451" height="826" alt="image" src="https://github.com/user-attachments/assets/b650debb-9492-4e82-8d06-6eff32b5a66c" />
<img width="453" height="831" alt="image" src="https://github.com/user-attachments/assets/2ae68ae6-61d8-4ae2-b575-f624e7b3acdf" />
<img width="460" height="835" alt="image" src="https://github.com/user-attachments/assets/c406a2ac-2bf9-4998-b412-0c02fbbac864" />
