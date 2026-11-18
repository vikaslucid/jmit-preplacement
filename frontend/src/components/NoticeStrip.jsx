import { Link } from 'react-router-dom';
import { api } from '../api.js';
import { useFetch } from './ui.jsx';

/** Whole days from today until the given yyyy-mm-dd date; negative when it has passed. */
function daysUntil(iso) {
  const [y, m, d] = iso.split('-').map(Number);
  const now = new Date();
  const today = Date.UTC(now.getFullYear(), now.getMonth(), now.getDate());
  return Math.round((Date.UTC(y, m - 1, d) - today) / 86400000);
}

const deadlineText = (iso) => {
  const n = daysUntil(iso);
  return n === 0 ? 'Last day is today' : n === 1 ? 'Last day is tomorrow' : `${n} days left to apply`;
};

/**
 * Placement notices on the home screen, so students do not have to go looking: open notices come first, new ones
 * are marked, and notices closing soonest are marked in a warning colour. Shows nothing when there are none.
 */
export default function NoticeStrip({ max = 3 }) {
  const state = useFetch(() => api.notices(), []);
  if (!state.data) return null;
  const open = state.data.notices.filter((n) => !n.closed && !n.deadlinePassed);
  if (open.length === 0) return null;
  // closing soonest first among those with a deadline within a week; the rest keep the board's order
  const urgent = (n) => n.lastDate && daysUntil(n.lastDate) <= 7;
  const list = [...open].sort((a, b) => (urgent(b) ? 1 : 0) - (urgent(a) ? 1 : 0)).slice(0, max);
  return (
    <div className="card stack" aria-label="Placement notices">
      <div className="row between">
        <h3>Placement notices {state.data.newCount > 0 && <span className="pill" style={{ marginLeft: 6 }}>{state.data.newCount} new</span>}</h3>
        <Link to="/notices" className="small">See all ({open.length})</Link>
      </div>
      {list.map((n) => (
        <div key={n.id} className="stack" style={{ gap: 4, paddingTop: 8, borderTop: '1px solid var(--line)' }}>
          <div className="row between">
            <b>{n.company}{n.roleTitle ? ` · ${n.roleTitle}` : ''}</b>
            <span className="row" style={{ gap: 6 }}>
              {n.isNew && <span className="pill">New</span>}
              {urgent(n) && <span className="pill warn">{deadlineText(n.lastDate)}</span>}
            </span>
          </div>
          <p className="small muted">{n.title}{n.lastDate && !urgent(n) ? ` · Apply by ${n.lastDate}` : ''}{n.driveDate ? ` · Drive ${n.driveDate}` : ''}</p>
          <div className="row">
            <Link to="/notices" className="btn light small">Read details</Link>
            {n.applyLink && <a className="btn small" href={n.applyLink} target="_blank" rel="noopener noreferrer">Apply</a>}
          </div>
        </div>
      ))}
    </div>
  );
}
