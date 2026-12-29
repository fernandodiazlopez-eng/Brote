import { useEffect, useState } from 'react';

const DAY = 24 * 60 * 60 * 1000;
const STORAGE_KEY = 'upgrade:last-workout-reminder';

export function WorkoutReminder({ workoutMs, language }: { workoutMs: number; language: string }) {
  const [reminder, setReminder] = useState<{ workoutMs: number; days: number } | null>(null);

  useEffect(() => {
    if (workoutMs <= 0) return;
    let lastAlert = 0;
    const check = () => {
      const now = Date.now();
      const days = Math.floor((now - workoutMs) / DAY);
      if (now - workoutMs <= 4 * DAY) return;
      try {
        const [storedWorkout, storedTime] = (localStorage.getItem(STORAGE_KEY) ?? '').split(':').map(Number);
        if (storedWorkout === workoutMs && storedTime <= now) lastAlert = Math.max(lastAlert, storedTime);
      } catch {
        // The current tab can still remember when it showed the banner.
      }
      const daysAtLastAlert = Math.floor((lastAlert - workoutMs) / DAY);
      const interval = DAY / (daysAtLastAlert >= 14 ? 3 : daysAtLastAlert >= 7 ? 2 : 1);
      if (lastAlert && now - lastAlert < interval) return;
      lastAlert = now;
      try {
        localStorage.setItem(STORAGE_KEY, `${workoutMs}:${now}`);
      } catch {
        // The current tab still has lastAlert.
      }
      setReminder({ workoutMs, days });
    };
    check();
    const timer = window.setInterval(check, 60_000);
    window.addEventListener('focus', check);
    return () => {
      window.clearInterval(timer);
      window.removeEventListener('focus', check);
    };
  }, [workoutMs]);

  if (!reminder || reminder.workoutMs !== workoutMs) return null;
  const english = language === 'en';
  return (
    <aside className="mb-4 flex items-center justify-between gap-3 rounded-xl border border-current/20 p-3 text-sm">
      <p role="status">
        {english
          ? `It's been over ${reminder.days} days since your last workout.`
          : `Han pasado más de ${reminder.days} días desde tu última rutina.`}
      </p>
      <button type="button" className="btn-secondary px-3 py-2" onClick={() => setReminder(null)}>
        {english ? 'Dismiss' : 'Cerrar'}
      </button>
    </aside>
  );
}
