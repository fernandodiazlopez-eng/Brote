import { spawnSync } from 'node:child_process';
import { cpSync, rmSync, mkdirSync } from 'node:fs';
const result = spawnSync(process.execPath, ['node_modules/vite/bin/vite.js', 'build'], {
  stdio: 'inherit', env: { ...process.env, UPGRADE_ANDROID: '1' }
});
if (result.status !== 0) process.exit(result.status || 1);
const dest = 'android-export/app/src/main/assets/dist';
rmSync(dest, { recursive: true, force: true }); mkdirSync(dest, { recursive: true });
cpSync('dist', dest, { recursive: true });
console.log('Interfaz Android preparada. Compila android-export con Gradle o Android Studio.');
