import { getAndroidBridge } from './androidBridge';
/** Permission dialogs are optional; rejection completes immediately, independently of health reads. */
export function requestNativePermission(kind: 'health' | 'notifications'): Promise<'granted' | 'denied'> {
  const native = getAndroidBridge();
  if (!native) return Promise.resolve('denied');
  if (kind === 'notifications' && native.timerNotificationsGranted()) return Promise.resolve('granted');
  return new Promise(resolve => {
    let settled = false;
    const finish = (granted: boolean) => {
      if (settled) return;
      settled = true; clearTimeout(timeout); window.removeEventListener('nativePermissionResult', result);
      resolve(granted ? 'granted' : 'denied');
    };
    const result = (event: Event) => {
      const detail = (event as CustomEvent<{kind:string;granted:boolean}>).detail;
      if (detail?.kind === kind) finish(detail.granted === true);
    };
    const timeout = setTimeout(() => finish(false), 15000);
    window.addEventListener('nativePermissionResult', result);
    try {
      if (kind === 'health') native.requestHealthConnectPermissions(); else native.requestTimerPermissions();
    } catch { finish(false); }
  });
}
