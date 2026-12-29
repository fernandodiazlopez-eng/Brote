import { useRef, type TouchEvent } from 'react';

const SWIPE_DISTANCE = 56;
const EDGE_MARGIN = 24;
const IGNORE_TARGETS = [
  '[data-tab-swipe-ignore]', '[role="dialog"]', '[role="alertdialog"]',
  '[role="button"]', '[role="slider"]', '[role="spinbutton"]', '[draggable="true"]',
  'input', 'textarea', 'select', 'button', 'a', 'summary',
  '[contenteditable]:not([contenteditable="false"])',
].join(',');

interface SwipeStart<T> {
  id: number;
  x: number;
  y: number;
  tab: T;
}

export function tabAfterSwipe<T>(tabs: readonly T[], activeTab: T, dx: number, dy: number): T | undefined {
  if (Math.abs(dx) < SWIPE_DISTANCE || Math.abs(dx) < Math.abs(dy) * 1.4) return;
  const index = tabs.indexOf(activeTab);
  if (index >= 0) return tabs[index - Math.sign(dx)];
}

export function useTabSwipe<T>(tabs: readonly T[], activeTab: T, selectTab: (tab: T) => void) {
  const touchStart = useRef<SwipeStart<T> | null>(null);

  return {
    onTouchStartCapture(event: TouchEvent<HTMLElement>) {
      touchStart.current = null;
      if (event.touches.length !== 1 || (event.target instanceof Element && event.target.closest(IGNORE_TARGETS))) return;
      const touch = event.touches[0];
      if (touch.clientX < EDGE_MARGIN || touch.clientX > window.innerWidth - EDGE_MARGIN) return;
      touchStart.current = { id: touch.identifier, x: touch.clientX, y: touch.clientY, tab: activeTab };
    },
    onTouchMoveCapture(event: TouchEvent<HTMLElement>) {
      const start = touchStart.current;
      if (!start) return;
      const touch = event.touches[0];
      if (event.touches.length !== 1 || touch.identifier !== start.id) {
        touchStart.current = null;
        return;
      }
      const verticalDistance = Math.abs(touch.clientY - start.y);
      if (verticalDistance >= 16 && verticalDistance > Math.abs(touch.clientX - start.x)) {
        touchStart.current = null;
      }
    },
    onTouchEndCapture(event: TouchEvent<HTMLElement>) {
      const start = touchStart.current;
      touchStart.current = null;
      if (!start || start.tab !== activeTab || event.touches.length !== 0) return;
      const touch = Array.from(event.changedTouches).find((candidate) => candidate.identifier === start.id);
      if (!touch) return;
      const next = tabAfterSwipe(tabs, activeTab, touch.clientX - start.x, touch.clientY - start.y);
      if (next !== undefined) selectTab(next);
    },
    onTouchCancelCapture() {
      touchStart.current = null;
    },
  };
}
