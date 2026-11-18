import { useCallback, useEffect, useState } from 'react';

/** Runs an async function when the screen opens and tracks loading and error state. */
export function useFetch(fn, deps = []) {
  const [state, setState] = useState({ data: null, error: null, loading: true });
  const run = useCallback(() => {
    setState((s) => ({ ...s, loading: true, error: null }));
    let cancelled = false;
    fn()
      .then((data) => { if (!cancelled) setState({ data, error: null, loading: false }); })
      .catch((error) => { if (!cancelled) setState({ data: null, error, loading: false }); });
    return () => { cancelled = true; };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, deps);
  useEffect(() => run(), [run]);
  return { ...state, reload: run };
}

/** Shows a spinner text, an error with a retry button, or the screen itself. */
export function Async({ state, children }) {
  if (state.loading && !state.data) return <p className="muted">Loading…</p>;
  if (state.error) {
    return (
      <div className="card stack">
        <p role="alert">{state.error.message}</p>
        <div><button className="btn small" onClick={state.reload}>Try again</button></div>
      </div>
    );
  }
  return children(state.data);
}

/** Horizontal progress bar. tone="soft" uses the second colour. */
export function Bar({ percent, tone }) {
  return (
    <div className={`bar ${tone === 'soft' ? 'nt' : ''}`} role="img" aria-label={`${percent} percent`}>
      <i style={{ width: `${percent}%` }} />
    </div>
  );
}

/** Round readiness meter. It fills in on load. tone="dark" is for use on the navy hero card. */
export function Ring({ value, tone, size = 132 }) {
  const [shown, setShown] = useState(0);
  useEffect(() => { const t = setTimeout(() => setShown(value), 80); return () => clearTimeout(t); }, [value]);
  const R = 52;
  const C = 2 * Math.PI * R;
  const dark = tone === 'dark';
  return (
    <div className="ring" style={{ width: size, height: size }}>
      <svg width={size} height={size} viewBox="0 0 132 132" aria-hidden="true">
        <circle cx="66" cy="66" r={R} fill="none" stroke={dark ? 'rgba(255,255,255,.18)' : 'var(--surface2)'} strokeWidth="12" />
        <circle cx="66" cy="66" r={R} fill="none" stroke={dark ? 'var(--accent)' : 'var(--brand)'} strokeWidth="12" strokeLinecap="round"
          strokeDasharray={C.toFixed(1)} strokeDashoffset={(C * (1 - shown / 100)).toFixed(1)}
          style={{ transition: 'stroke-dashoffset 1s cubic-bezier(.2,.8,.2,1)' }} />
      </svg>
      <div className="v" style={dark ? { color: '#fff' } : undefined}>
        <b className="num">{value}</b><span className="small" style={{ opacity: .75 }}>of 100</span>
      </div>
    </div>
  );
}

/** Small line icons, so the app does not depend on emoji fonts. */
export function Icon({ name, size = 20 }) {
  const paths = {
    flame: 'M12 3c1 3.5-1.5 5-1.5 7.5a2.5 2.5 0 0 0 5 0c0-1-.4-1.8-1-2.6 2.8 1.4 4.5 4 4.5 6.6a7 7 0 0 1-14 0c0-3.6 2.2-6 4.5-8.4C10.3 5.4 11.2 4.4 12 3z',
    bolt: 'M13 2 4 14h6l-1 8 9-12h-6z',
    target: 'M12 3a9 9 0 1 0 9 9M12 7a5 5 0 1 0 5 5M12 11a1 1 0 1 0 1 1M12 12l8-8M17 3v4h4',
    trophy: 'M7 4h10v5a5 5 0 0 1-10 0zM7 6H4v1a3 3 0 0 0 3 3M17 6h3v1a3 3 0 0 1-3 3M12 14v4M8 21h8M10 18h4',
    lock: 'M6 11h12v9H6zM8 11V8a4 4 0 0 1 8 0v3',
    check: 'M5 13l4 4L19 7',
    play: 'M8 5v14l11-7z',
    users: 'M9 11a3.5 3.5 0 1 0 0-7 3.5 3.5 0 0 0 0 7zM2.5 20a6.5 6.5 0 0 1 13 0M16 4.3a3.5 3.5 0 0 1 0 6.4M18 14.2a6.5 6.5 0 0 1 3.5 5.8',
    alert: 'M12 4 3 20h18zM12 10v4M12 17.5v.5',
    clock: 'M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18zM12 7v5l3 2',
    star: 'M12 3l2.7 5.6 6.1.9-4.4 4.3 1 6.1L12 17l-5.4 2.9 1-6.1L3.2 9.5l6.1-.9z',
  };
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8"
      strokeLinecap="round" strokeLinejoin="round" aria-hidden="true"><path d={paths[name]} /></svg>
  );
}

export const BAND_LABEL = {
  GETTING_STARTED: ['Getting started', 'bad'],
  BUILDING: ['Building', 'warn'],
  INTERVIEW_READY: ['Interview-ready', 'good'],
};

export function BandPill({ band }) {
  const [label, tone] = BAND_LABEL[band] || [band, 'plain'];
  return <span className={`pill ${tone}`}>{label}</span>;
}

/** "75%" or "not tried". */
export function Percent({ value }) {
  return value == null ? <span className="muted">not tried</span> : <span className="num">{value}%</span>;
}
