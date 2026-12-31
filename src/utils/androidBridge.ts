import type { HealthMetric } from '../types';
export interface AndroidHealthSummary {
  steps: number | null; dateIso: string; syncedAt: string;
  isHealthConnectAvailable: boolean; hasPermissions: boolean;
  grantedMetrics: string[]; permissionCount?: number; requestedPermissionCount?: number;
  history: { dateIso: string; metrics: Record<string, HealthMetric> }[];
  readErrors?: string[]; error?: string;
}
export interface UpgradeAndroidBridge {
  setLightSystemBars?(light: boolean): void;
  startTimer(seconds: number, label: string): void;
  stopTimer(): void;
  saveBackup(content: string): void;
  getTimerState(): string;
  requestTimerPermissions(): void;
  timerNotificationsGranted(): boolean;
  syncRoutineReminders?(lastWorkoutMs: number, plannedDates: string, language: string): void;
  exactAlarmsAllowed(): boolean;
  openExactAlarmSettings(): void;
  openHealthSettings(): void;
  getHealthSummary(): string;
  requestHealthSync(): void;
  refreshHealthHistory(): void;
  isMusicPlaying(): boolean;
  requestHealthConnectPermissions(): void;
}
export function getAndroidBridge(): UpgradeAndroidBridge | undefined {
  return typeof window === 'undefined' ? undefined :
    (window as unknown as { AndroidBridge?: UpgradeAndroidBridge }).AndroidBridge;
}
export function readAndroidHealth(): AndroidHealthSummary | null {
  try {
    const raw = getAndroidBridge()?.getHealthSummary();
    const value = raw ? JSON.parse(raw) : null;
    return value && typeof value.hasPermissions === 'boolean' ? value : null;
  } catch { return null; }
}
