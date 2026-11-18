// Small helpers to show usage numbers in plain words.

/** 125 -> "2 h 5 min", 45 -> "45 min", 0 -> "under 1 min". */
export function fmtMinutes(m) {
  if (!m) return 'under 1 min';
  const h = Math.floor(m / 60);
  const r = m % 60;
  return h ? `${h} h ${r} min` : `${r} min`;
}

/** An ISO time from the server, shown in the viewer's own time zone. Null means "never". */
export function fmtWhen(iso) {
  if (!iso) return 'Never';
  const d = new Date(iso);
  const now = new Date();
  const time = d.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
  if (d.toDateString() === now.toDateString()) return `Today ${time}`;
  const yesterday = new Date(now); yesterday.setDate(now.getDate() - 1);
  if (d.toDateString() === yesterday.toDateString()) return `Yesterday ${time}`;
  return `${d.toLocaleDateString([], { day: 'numeric', month: 'short', year: 'numeric' })} ${time}`;
}
