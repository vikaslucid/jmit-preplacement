import { fmtMinutes } from './format.js';

/** Minutes in the app for each of the last 14 days. Plain SVG, no chart library, works on a phone. */
export function MinutesChart({ days }) {
  const max = Math.max(10, ...days.map((d) => d.minutes));
  const W = 320, H = 110, pad = 18, bw = (W - pad * 2) / days.length;
  const total = days.reduce((a, d) => a + d.minutes, 0);
  return (
    <figure style={{ margin: 0 }}>
      <svg viewBox={`0 0 ${W} ${H}`} style={{ width: '100%', maxWidth: 560, display: 'block' }} role="img"
        aria-label={`Minutes in the app per day over the last ${days.length} days. Total ${fmtMinutes(total)}.`}>
        {days.map((d, i) => {
          const h = (d.minutes / max) * (H - 38);
          const x = pad + i * bw;
          return (
            <g key={d.day}>
              <rect x={x + 2} y={H - 22 - h} width={bw - 4} height={Math.max(h, d.minutes ? 2 : 0)} rx="2" fill="var(--brand)">
                <title>{`${d.day}: ${d.minutes} min`}</title>
              </rect>
              <text x={x + bw / 2} y={H - 8} textAnchor="middle" fontSize="8" fill="var(--muted)">{Number(d.day.slice(8))}</text>
            </g>
          );
        })}
        <line x1={pad} x2={W - pad} y1={H - 22} y2={H - 22} stroke="var(--surface2)" />
      </svg>
      <figcaption className="small muted">Last 14 days: {fmtMinutes(total)} in total. Tallest bar: {max} min.</figcaption>
    </figure>
  );
}

/** Every scored quiz result in order, so improvement (or a stall) is visible at a glance. */
export function ScoreHistory({ attempts }) {
  const scored = attempts.filter((a) => a.scored);
  if (scored.length === 0) return <p className="small muted">No scored quizzes yet.</p>;
  const W = 320, H = 120, pad = 20;
  const step = scored.length > 1 ? (W - pad * 2) / (scored.length - 1) : 0;
  const pts = scored.map((a, i) => [pad + i * step, H - 20 - (a.percent / 100) * (H - 36), a]);
  const first = scored[0].percent, last = scored[scored.length - 1].percent;
  return (
    <figure style={{ margin: 0 }}>
      <svg viewBox={`0 0 ${W} ${H}`} style={{ width: '100%', maxWidth: 560, display: 'block' }} role="img"
        aria-label={`Scores of ${scored.length} scored quizzes, from ${first} percent to ${last} percent.`}>
        {[0, 50, 100].map((v) => {
          const y = H - 20 - (v / 100) * (H - 36);
          return (
            <g key={v}>
              <line x1={pad} x2={W - pad} y1={y} y2={y} stroke="var(--surface2)" />
              <text x={2} y={y + 3} fontSize="8" fill="var(--muted)">{v}</text>
            </g>
          );
        })}
        {pts.length > 1 && <polyline fill="none" stroke="var(--brand)" strokeWidth="2" points={pts.map((p) => `${p[0]},${p[1]}`).join(' ')} />}
        {pts.map(([x, y, a], i) => (
          <circle key={i} cx={x} cy={y} r="3.5" fill="var(--brand)">
            <title>{`${a.topic}${a.level ? ' ' + a.level.toLowerCase() : ''}: ${a.percent}%`}</title>
          </circle>
        ))}
      </svg>
      <figcaption className="small muted">Percent score of each scored quiz, oldest to newest.</figcaption>
    </figure>
  );
}
