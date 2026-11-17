import test from 'node:test';
import assert from 'node:assert/strict';
import { requestNativePermission } from './nativePermissions.ts';
function setup(overrides: Record<string, unknown> = {}) {
  const target = new EventTarget() as EventTarget & {AndroidBridge: unknown};
  const send = (kind: string, granted: boolean) => target.dispatchEvent(new CustomEvent('nativePermissionResult',{detail:{kind,granted}}));
  target.AndroidBridge = { timerNotificationsGranted:()=>false,
    requestTimerPermissions:()=>send('notifications',false), requestHealthConnectPermissions:()=>send('health',false), ...overrides };
  Object.assign(globalThis,{window:target});
  return {target,send};
}
test('rejecting notifications completes immediately, with no polling delay', async () => {
  setup();const start=Date.now();assert.equal(await requestNativePermission('notifications'),'denied');assert.ok(Date.now()-start<500);
});
test('rejecting health completes without waiting for any health data', async () => {
  setup();const start=Date.now();assert.equal(await requestNativePermission('health'),'denied');assert.ok(Date.now()-start<500);
});
test('only the matching permission result completes a request', async () => {
  const {send}=setup({requestHealthConnectPermissions:()=>{queueMicrotask(()=>{send('notifications',false);send('health',true);});}});
  assert.equal(await requestNativePermission('health'),'granted');
});
test('unavailable native permission dialog does not block navigation', async () => {
  setup({requestHealthConnectPermissions:()=>{throw new Error('Unavailable');}});
  assert.equal(await requestNativePermission('health'),'denied');
});
