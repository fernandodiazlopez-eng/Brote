import test from 'node:test';
import assert from 'node:assert/strict';
import { mergeHealthHistory, sanitizeHealthDay } from './healthData.ts';
import { createInitialAppState, serializeAppStateBackup, parseAppStateBackup } from './localStorageState.ts';
const iso = '2026-11-15';
const metric = (value: number) => ({ value, unit: '', label: 'Total', group: 'Pasos' });
test('daily health totals update the wheel without doubling, including corrections to zero', () => {
  const saved = { [iso]: { plannedRoutineIds: [], completedWorkouts: [], steps: 9000 } };
  const first = mergeHealthHistory(saved, [{dateIso:iso,metrics:{'StepsRecord.COUNT_TOTAL':metric(4321)}}], '2026-11-15T12:00:00Z', true);
  assert.equal(first[iso].steps, 4321);
  const second = mergeHealthHistory(first, [{dateIso:iso,metrics:{'StepsRecord.COUNT_TOTAL':metric(4321)}}], '2026-11-15T12:01:00Z', true);
  assert.equal(second[iso].steps, 4321);
  const zero = mergeHealthHistory(second, [{dateIso:iso,metrics:{'StepsRecord.COUNT_TOTAL':metric(0)}}], '2026-11-15T12:02:00Z', true);
  assert.equal(zero[iso].steps, 0);
});
test('turning off the wheel connection still saves health history', () => {
  const saved = { [iso]: { plannedRoutineIds: [], completedWorkouts: [], steps: 500 } };
  const merged = mergeHealthHistory(saved, [{dateIso:iso,metrics:{'StepsRecord.COUNT_TOTAL':metric(7000)}}], '', false);
  assert.equal(merged[iso].steps, 500);
  assert.equal(merged[iso].health?.metrics['StepsRecord.COUNT_TOTAL'].value,7000);
});
test('health-only days survive backup export and import', () => {
  const state = createInitialAppState(iso);
  state.daysByIso = mergeHealthHistory({}, [{dateIso:iso,metrics:{'WeightRecord.WEIGHT_AVG':{value:75.2,unit:'kg',label:'media',group:'Peso'}}}], '2026-11-15T12:00:00Z', true);
  const restored = parseAppStateBackup(serializeAppStateBackup(state),iso);
  assert.equal(restored?.daysByIso[iso].health?.metrics['WeightRecord.WEIGHT_AVG'].value,75.2);
});
test('nonfinite or missing measurements are not displayed as real data', () => {
  assert.equal(sanitizeHealthDay({metrics:{broken:{...metric(Infinity)}}}),undefined);
});
test('automatic music is the default and explicit off survives hydration', () => {
  const state=createInitialAppState(iso);
  assert.equal(state.bugMusicMode,'auto');
  state.bugMusicMode='off';
  assert.equal(parseAppStateBackup(serializeAppStateBackup(state),iso)?.bugMusicMode,'off');
});
