import { useEffect, useState } from 'react';
import { Activity, ChevronRight, RefreshCw } from 'lucide-react';
import { getAndroidBridge, readAndroidHealth } from '../utils/androidBridge';
export function AndroidHealthCard({ onEnableSteps }: { onEnableSteps: () => void }) {
  const native = getAndroidBridge();
  const [health, setHealth] = useState(readAndroidHealth);
  const [expanded, setExpanded] = useState(false);
  const [exact, setExact] = useState(() => native?.exactAlarmsAllowed());
  const [notifications, setNotifications] = useState(() => native?.timerNotificationsGranted());
  useEffect(() => {
    if (!native) return;
    const update = () => { setHealth(readAndroidHealth()); setExact(native.exactAlarmsAllowed()); setNotifications(native.timerNotificationsGranted()); };
    window.addEventListener('nativeHealthUpdate', update); window.addEventListener('focus', update);
    return () => { window.removeEventListener('nativeHealthUpdate', update); window.removeEventListener('focus', update); };
  }, []);
  if (!native) return null;
  return <section className="pt-3 border-t border-subtle space-y-3" aria-label="Conexiones de salud">
    <p className="font-display text-xs font-semibold uppercase tracking-wider text-fg-secondary">Conexiones</p>
    <button className="btn-secondary w-full min-h-[44px] px-3.5 py-2 flex items-center justify-between gap-3 text-left" onClick={() => setExpanded(!expanded)} aria-expanded={expanded}>
      <span className="flex items-center gap-2.5"><Activity className="w-4 h-4 text-accent"/><span className="text-sm font-semibold text-fg">Salud y actividad</span></span>
      <span className="flex items-center gap-2 text-[10px] font-mono uppercase text-accent">{health?.hasPermissions ? 'Conectado' : 'Conectar'}<ChevronRight className={`w-4 h-4 ${expanded ? 'rotate-90' : ''}`}/></span>
    </button>
    {expanded && <div className="rounded-[4px] bg-canvas border border-subtle p-3 space-y-3">
      <p className="text-xs text-fg-secondary">{health?.error || (health && !health.isHealthConnectAvailable ? 'Health Connect no está disponible. Puedes abrir sus ajustes para comprobarlo.' : 'Conecta los datos que tu móvil y tus apps guardan en Health Connect. Se muestran y guardan en Estadísticas; los pasos actualizan tu rueda.')}</p>
      <p className="font-mono text-[10px] text-fg-muted">{health?.permissionCount ?? 0} permisos concedidos · solo lectura</p>
      <button className="btn-primary w-full min-h-[40px] text-xs uppercase tracking-wide" onClick={() => { onEnableSteps(); native.requestHealthConnectPermissions(); }}>Elegir datos que compartir</button>
      <div className="grid grid-cols-2 gap-2">
        <button className="btn-secondary min-h-[38px] text-xs flex items-center justify-center gap-2" onClick={() => native.refreshHealthHistory()}><RefreshCw className="w-3 h-3"/>Sincronizar</button>
        <button className="btn-secondary min-h-[38px] text-xs" onClick={() => native.openHealthSettings()}>Health Connect</button>
      </div>
      {!exact && <button className="btn-secondary w-full min-h-[38px] text-xs" onClick={() => native.openExactAlarmSettings()}>Permitir alarmas exactas</button>}
      {!notifications && <button className="btn-secondary w-full min-h-[38px] text-xs" onClick={() => native.requestTimerPermissions()}>Permitir notificaciones</button>}
    </div>}
  </section>;
}
