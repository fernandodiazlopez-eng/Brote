# Upgrade Fitness para Android

Este repositorio, llamado Brote, contiene el código de Upgrade Fitness. La versión de Android es la **1.1.1** y es compatible con Android 9 o posterior. Incluye registro de entrenamientos, temporizador de descanso y lectura opcional de Health Connect.

Para compilar, instala JDK 21, Node.js 24, pnpm 11 y el SDK de Android 37. Configura `ANDROID_HOME` o abre `android-export` con Android Studio.

```text
pnpm install --frozen-lockfile
pnpm android:assets
cd android-export
```

Ejecuta `gradlew.bat :app:assembleDebug` en Windows o `./gradlew :app:assembleDebug` en macOS y Linux. La APK de pruebas queda en `android-export/app/build/outputs/apk/debug/app-debug.apk`.

Consulta [ANDROID.md](ANDROID.md) para ver los cambios de la 1.1.1 y cómo funcionan los permisos.
<img width="465" height="812" alt="image" src="https://github.com/user-attachments/assets/88b34dce-92f1-470c-ac78-134eea9cb1e9" />
<img width="458" height="828" alt="image" src="https://github.com/user-attachments/assets/e9138b06-9315-4f22-a840-12a949d81763" />
<img width="447" height="788" alt="image" src="https://github.com/user-attachments/assets/716e1df3-2b66-4262-af1f-ab9a3a8e5b6b" />
<img width="451" height="826" alt="image" src="https://github.com/user-attachments/assets/b650debb-9492-4e82-8d06-6eff32b5a66c" />
<img width="453" height="831" alt="image" src="https://github.com/user-attachments/assets/2ae68ae6-61d8-4ae2-b575-f624e7b3acdf" />
<img width="460" height="835" alt="image" src="https://github.com/user-attachments/assets/c406a2ac-2bf9-4998-b412-0c02fbbac864" />
