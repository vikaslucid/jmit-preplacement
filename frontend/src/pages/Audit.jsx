import { useState } from 'react';
import { api } from '../api.js';
import { Async, useFetch } from '../components/ui.jsx';
import { fmtWhen } from '../components/format.js';

const FILTERS = [['', 'Everything'], ['question', 'Questions'], ['video', 'Videos'], ['mentee', 'Mentees'],
  ['mentor', 'Mentors'], ['student', 'Assignments'], ['password', 'Passwords'], ['account', 'Deletions'], ['login', 'Lockouts']];

/** HOD only: who changed what, newest first. */
export default function Audit() {
  const [page, setPage] = useState(0);
  const [action, setAction] = useState('');
  const state = useFetch(() => api.audit({ page, size: 25, action }), [page, action]);
  return (
    <div className="stack">
      <div>
        <h2>Audit log</h2>
        <p className="muted small">Changes made by mentors and the admin, and security events. It cannot be edited.</p>
      </div>
      <div className="row">
        <label className="small" htmlFor="aF" style={{ margin: 0 }}>Show</label>
        <select id="aF" value={action} onChange={(e) => { setAction(e.target.value); setPage(0); }}>
          {FILTERS.map(([v, l]) => <option key={v} value={v}>{l}</option>)}
        </select>
      </div>
      <Async state={state}>
        {(r) => (
          <div className="card stack">
            <div className="scroll">
              <table>
                <thead><tr><th>When</th><th>Who</th><th>What</th><th>About</th></tr></thead>
                <tbody>
                  {r.events.length === 0 && <tr><td colSpan="4" className="muted">Nothing recorded yet.</td></tr>}
                  {r.events.map((e) => (
                    <tr key={e.id}>
                      <td className="small">{fmtWhen(e.at)}</td>
                      <td className="small">{e.actorEmail || 'system'}</td>
                      <td><span className="mono small">{e.action}</span></td>
                      <td className="small">{e.target}{e.details && <div className="muted">{e.details}</div>}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <div className="row between">
              <button className="btn ghost small" disabled={page === 0} onClick={() => setPage(page - 1)}>Newer</button>
              <span className="small muted">{r.total} events</span>
              <button className="btn ghost small" disabled={(page + 1) * r.size >= r.total} onClick={() => setPage(page + 1)}>Older</button>
            </div>
          </div>
        )}
      </Async>
    </div>
  );
}
