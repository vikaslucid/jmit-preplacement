import { Link } from 'react-router-dom';
import { Icon } from './ui.jsx';

/**
 * The top of the mentor and Admin dashboards: headline numbers, how readiness is spread, and who needs a nudge.
 * Everything here describes the whole group (the server works it out), not just the page of the table.
 */
export default function Insights({ c, onRemind }) {
  const i = c.insights;
  if (!i) return null;
  const pct = i.students ? Math.round((100 * i.interviewReady) / i.students) : 0;
  const kpis = [
    { icon: 'users', label: 'Students', value: i.students },
    { icon: 'target', label: 'Average readiness', value: i.averageReadiness, unit: '/ 100' },
    { icon: 'star', label: 'Interview-ready', value: i.interviewReady, unit: `${pct}%`, good: true },
    { icon: 'clock', label: 'Inactive 7+ days', value: i.inactive7, warn: i.inactive7 > 0 },
    { icon: 'alert', label: 'Not started', value: i.notStarted, warn: i.notStarted > 0 },
  ];
  return (
    <div className="stack">
      <div className="kpis">
        {kpis.map((k) => (
          <div className="card kpi" key={k.label}>
            <span className={`ico ${k.good ? 'done' : k.warn ? 'warn' : ''}`}><Icon name={k.icon} size={22} /></span>
            <div>
              <div><b className="num big">{k.value}</b>{k.unit && <span className="muted small"> {k.unit}</span>}</div>
              <div className="small muted">{k.label}</div>
            </div>
          </div>
        ))}
      </div>

      <div className="grid g2">
        <div className="card stack">
          <div><h3>Readiness spread</h3><p className="small muted">How many students fall in each score range.</p></div>
          <Columns buckets={i.readinessBuckets} total={i.students} />
        </div>
        <div className="card stack">
          <div><h3>Needs attention</h3><p className="small muted">The students a mentor should contact first.</p></div>
          {i.attention.length === 0 ? (
            <p className="allgood"><Icon name="check" size={18} /> Everyone is logged in and practising. Nice work.</p>
          ) : (
            <ul className="attn">
              {i.attention.map((a) => (
                <li key={a.id}>
                  <span className={`sev s${a.severity}`} title={a.severity === 3 ? 'Urgent' : a.severity === 2 ? 'Soon' : 'Watch'} />
                  <div className="who2">
                    <Link to={`/student/${a.id}`}>{a.name}</Link>
                    <div className="small muted">{a.reason}</div>
                  </div>
                  {onRemind && <button className="btn ghost small" onClick={() => onRemind(a)}>Remind</button>}
                </li>
              ))}
            </ul>
          )}
        </div>
      </div>
    </div>
  );
}

const RANGES = ['0 to 19', '20 to 39', '40 to 59', '60 to 79', '80 to 100'];

/** Five thin columns with the count above each and the score range below. One hue: height carries the value. */
function Columns({ buckets, total }) {
  const max = Math.max(1, ...buckets);
  return (
    <div className="cols" role="img" aria-label={`Students by readiness range: ${buckets.map((b, k) => `${RANGES[k]}: ${b}`).join(', ')}`}>
      {buckets.map((b, k) => (
        <div className="col" key={RANGES[k]} title={`${b} student${b === 1 ? '' : 's'} scored ${RANGES[k]}`}>
          <span className="num cnt">{b}</span>
          <div className="track"><i style={{ height: `${(100 * b) / max}%` }} /></div>
          <span className="small muted rng">{RANGES[k]}</span>
        </div>
      ))}
      {total === 0 && <p className="small muted" style={{ gridColumn: '1/-1' }}>No students yet.</p>}
    </div>
  );
}

/** Admin only: one thin bar per mentor, ordered by average readiness, with the group size beside it. */
export function MentorCompare({ list }) {
  const rows = list.filter((m) => m.menteeCount > 0).sort((a, b) => b.averageReadiness - a.averageReadiness);
  if (rows.length === 0) return null;
  return (
    <div className="card stack">
      <div><h3>Mentor groups compared</h3><p className="small muted">Average readiness of each mentor's students.</p></div>
      <div className="hbars">
        {rows.map((m) => (
          <div className="hrow" key={m.id}
            title={`${m.name}: ${m.menteeCount} students, average readiness ${m.averageReadiness}, ${m.gettingStartedCount} just getting started`}>
            <span className="nm">{m.name}</span>
            <div className="bar"><i style={{ width: `${m.averageReadiness}%` }} /></div>
            <span className="num v">{m.averageReadiness}</span>
            <span className="small muted n">{m.menteeCount} {m.menteeCount === 1 ? 'student' : 'students'}{m.gettingStartedCount ? ` · ${m.gettingStartedCount} to start` : ''}</span>
          </div>
        ))}
      </div>
    </div>
  );
}
