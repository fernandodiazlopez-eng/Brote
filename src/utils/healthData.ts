import type { DailyActivityRecord, HealthDayRecord, HealthMetric } from '../types';
export function sanitizeHealthDay(raw: unknown): HealthDayRecord | undefined {
  if (!raw || typeof raw !== 'object') return undefined;
  const source = raw as Partial<HealthDayRecord>;
  if (!source.metrics || typeof source.metrics !== 'object') return undefined;
  const metrics: Record<string, HealthMetric> = {};
  for (const [key, value] of Object.entries(source.metrics)) {
    if (!value || typeof value.value !== 'number' || !Number.isFinite(value.value) ||
      typeof value.label !== 'string' || typeof value.group !== 'string' || typeof value.unit !== 'string') continue;
    metrics[key] = { value: value.value, label: value.label.slice(0,100), group: value.group.slice(0,100), unit: value.unit.slice(0,30),
      ...(typeof value.measuredAt === 'string' ? { measuredAt: value.measuredAt } : {}) };
  }
  return Object.keys(metrics).length ? { metrics, syncedAt: typeof source.syncedAt === 'string' ? source.syncedAt : '' } : undefined;
}
export function mergeHealthHistory(days: Record<string, DailyActivityRecord>, history: unknown[], syncedAt: string,
  syncSteps: boolean): Record<string, DailyActivityRecord> {
  const next = { ...days };
  for (const raw of history) {
    if (!raw || typeof raw !== 'object') continue;
    const day = raw as { dateIso?: string; metrics?: unknown };
    if (!day.dateIso || !/^\d{4}-\d{2}-\d{2}$/.test(day.dateIso)) continue;
    const health = sanitizeHealthDay({ metrics: day.metrics, syncedAt });
    if (!health) continue;
    const current = next[day.dateIso] || { plannedRoutineIds: [], completedWorkouts: [], steps: 0 };
    const total = health.metrics['StepsRecord.COUNT_TOTAL']?.value;
    // Totals replace totals: never add another app's entire day on top of saved steps.
    const steps = syncSteps && total !== undefined ? Math.min(200000, Math.max(0, Math.round(total))) : current.steps;
    next[day.dateIso] = { ...current, steps, health: { ...health, metrics: { ...current.health?.metrics, ...health.metrics } } };
  }
  return next;
}
