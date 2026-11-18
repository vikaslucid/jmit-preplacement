import { useEffect } from 'react';
import { api } from './api.js';

const PING_EVERY_MS = 60_000;     // one small request a minute
const IDLE_AFTER_MS = 3 * 60_000; // stop counting if nothing was touched for 3 minutes

/**
 * Tells the server the person is using the app, so time spent and last activity are saved on their account.
 * It only reports while the page is visible AND the person has recently touched it, so leaving the tab open
 * overnight does not count. The server decides how much time each report is worth.
 */
export function useActivity(enabled, refreshSession) {
  useEffect(() => {
    if (!enabled) return undefined;
    let lastTouch = Date.now();
    const touch = () => { lastTouch = Date.now(); };
    const events = ['pointerdown', 'keydown', 'scroll', 'touchstart'];
    events.forEach((e) => window.addEventListener(e, touch, { passive: true }));

    const ping = () => {
      if (document.visibilityState !== 'visible') return;
      if (Date.now() - lastTouch > IDLE_AFTER_MS) return;
      api.ping().catch(() => { /* a missed ping only loses a minute of counting */ });
    };
    ping();
    const timer = setInterval(ping, PING_EVERY_MS);
    document.addEventListener('visibilitychange', ping);

    // A fresh token every 45 minutes keeps people who are actively studying from being logged out.
    const refresher = refreshSession ? setInterval(() => { refreshSession().catch(() => {}); }, 45 * 60_000) : null;

    return () => {
      clearInterval(timer);
      if (refresher) clearInterval(refresher);
      events.forEach((e) => window.removeEventListener(e, touch));
      document.removeEventListener('visibilitychange', ping);
    };
  }, [enabled, refreshSession]);
}
