import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../auth.jsx';
import { CHECKED, COMPANIES, SOURCES } from '../content/hiring.js';

/** How TCS and Infosys select freshers, and which part of this app prepares you for each stage. */
export default function Hiring() {
  const { user } = useAuth();
  const student = user.role === 'STUDENT';
  const [id, setId] = useState(COMPANIES[0].id);
  const c = COMPANIES.find((x) => x.id === id);
  return (
    <div className="stack">
      <h2>How companies select freshers</h2>
      <p className="muted small">
        Summarised from public preparation guides, checked {CHECKED}. Every company changes its process each hiring cycle,
        so always read the official notice on the company's careers page before you apply.
      </p>
      <div className="row" style={{ gap: 8 }}>
        {COMPANIES.map((x) => (
          <button key={x.id} className={`btn small ${x.id === id ? '' : 'ghost'}`} onClick={() => setId(x.id)}>{x.name}</button>
        ))}
      </div>

      <div className="card stack">
        <h3 style={{ margin: 0 }}>{c.name}: {c.headline}</h3>
        <table><tbody>
          {c.glance.map(([k, v]) => <tr key={k}><td style={{ width: '30%' }}><b>{k}</b></td><td>{v}</td></tr>)}
        </tbody></table>
      </div>

      <div className="card stack">
        <h3 style={{ margin: 0 }}>The stages, in order</h3>
        <ol style={{ margin: 0, paddingLeft: 20 }}>
          {c.stages.map(([k, v]) => <li key={k} style={{ marginBottom: 8 }}><b>{k}.</b> {v}</li>)}
        </ol>
      </div>

      <div className="card stack">
        <h3 style={{ margin: 0 }}>Roles and what separates them</h3>
        <table><tbody>
          {c.tracks.map(([k, v]) => <tr key={k}><td style={{ width: '30%' }}><b>{k}</b></td><td>{v}</td></tr>)}
        </tbody></table>
        <p className="small muted">Package figures are what preparation sites report for recent batches. Your offer letter is the only source that counts.</p>
      </div>

      {c.extras && (
        <div className="card stack">
          <h3 style={{ margin: 0 }}>Two Infosys-specific routes</h3>
          {c.extras.map(([k, v]) => <p key={k}><b>{k}.</b> {v}</p>)}
        </div>
      )}

      <div className="card stack">
        <h3 style={{ margin: 0 }}>How to prepare here</h3>
        {c.prepare.map(([k, v, to]) => (
          <div key={k} className="row between" style={{ gap: 8, flexWrap: 'wrap' }}>
            <span style={{ flex: 1, minWidth: 220 }}><b>{k}.</b> {v}</span>
            {to && (student || to === '/coding') && <Link className="btn ghost small" to={to}>Open</Link>}
          </div>
        ))}
      </div>

      <details className="card">
        <summary><b>Sources</b></summary>
        <ul>
          {SOURCES.map(([t, u]) => <li key={u}><a href={u} target="_blank" rel="noopener noreferrer">{t}</a></li>)}
        </ul>
      </details>
    </div>
  );
}
