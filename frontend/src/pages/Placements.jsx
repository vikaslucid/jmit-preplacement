import { useState } from 'react';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import { Async, useFetch } from '../components/ui.jsx';

const lpa = (v) => (v == null ? '-' : `${Number(v).toFixed(2)} LPA`);

/**
 * Placement outcomes. A student sees their own offers. A mentor records and sees offers of their mentees, an HOD of
 * their department, the Admin of every department (with department-wise placement numbers).
 */
export default function Placements() {
  const { user } = useAuth();
  const staff = user.role !== 'STUDENT';
  const manager = user.role === 'HOD' || user.role === 'VIEWER';
  const list = useFetch(() => api.placements(), []);
  const stats = useFetch(() => (manager ? api.placementStats() : Promise.resolve(null)), []);
  const reloadAll = () => { list.reload(); stats.reload(); };

  async function remove(p) {
    if (!window.confirm(`Remove ${p.company} offer for ${p.studentName}?`)) return;
    try { await api.deletePlacement(p.id); reloadAll(); } catch (e) { alert(e.message); }
  }

  return (
    <div className="stack">
      <h2>{staff ? 'Placements' : 'My offers'}</h2>
      {manager && <Stats stats={stats} />}
      {staff && <AddOffer onAdded={reloadAll} />}
      <div className="card stack">
        <h3>{staff ? 'Offers recorded' : 'Your offers'}</h3>
        <Async state={list}>
          {(rows) => rows.length === 0 ? (
            <p className="muted small">{staff ? 'No offers recorded yet.' : 'No offers recorded yet. Keep practising; your mentor adds your offer here when you are placed.'}</p>
          ) : (
            <div className="scroll">
              <table>
                <thead><tr>{staff && <th>Student</th>}<th>Company</th><th>Role</th><th>Package</th><th>Date</th>{staff && <th></th>}</tr></thead>
                <tbody>
                  {rows.map((p) => (
                    <tr key={p.id}>
                      {staff && <td>{p.studentName}<div className="small muted">{[p.department, p.batch].filter(Boolean).join(' · ')}</div></td>}
                      <td><b>{p.company}</b></td><td>{p.jobRole || '-'}</td><td>{lpa(p.packageLpa)}</td><td>{p.offeredOn}</td>
                      {staff && <td><button className="btn ghost small" onClick={() => remove(p)}>Remove</button></td>}
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Async>
      </div>
    </div>
  );
}

function Stats({ stats }) {
  return (
    <Async state={stats}>
      {(s) => s && (
        <div className="stack">
          <div className="kpis" style={{ gridTemplateColumns: 'repeat(auto-fit, minmax(170px, 1fr))' }}>
            <Kpi label="Students placed" value={`${s.total.placedStudents} of ${s.total.students}`} />
            <Kpi label="Placement rate" value={`${s.total.placementPercent}%`} />
            <Kpi label="Average package" value={lpa(s.total.averageLpa)} />
            <Kpi label="Highest package" value={lpa(s.total.highestLpa)} />
          </div>
          {s.departments.length > 0 && (
            <div className="card stack">
              <h3>By department</h3>
              <div className="scroll">
                <table>
                  <thead><tr><th>Dept</th><th>Students</th><th>Placed</th><th>Rate</th><th>Offers</th><th>Average</th><th>Median</th><th>Highest</th><th>Top recruiters</th></tr></thead>
                  <tbody>
                    {s.departments.map((d) => (
                      <tr key={d.department}>
                        <td><b>{d.department}</b></td><td className="num">{d.students}</td><td className="num">{d.placedStudents}</td>
                        <td className="num">{d.placementPercent}%</td><td className="num">{d.offers}</td>
                        <td>{lpa(d.averageLpa)}</td><td>{lpa(d.medianLpa)}</td><td>{lpa(d.highestLpa)}</td>
                        <td className="small">{d.topCompanies.map((c) => `${c.company} (${c.offers})`).join(', ') || '-'}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              <p className="small muted">Average and median use each student's best offer. A student with several offers counts once as placed.</p>
            </div>
          )}
        </div>
      )}
    </Async>
  );
}

function Kpi({ label, value }) {
  return <div className="card kpi"><div><div className="big">{value}</div><div className="small muted">{label}</div></div></div>;
}

function AddOffer({ onAdded }) {
  const empty = { studentEmail: '', company: '', jobRole: '', packageLpa: '', offeredOn: '' };
  const [form, setForm] = useState(empty);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  async function submit(e) {
    e.preventDefault();
    setError(''); setBusy(true);
    try {
      await api.addPlacement({ ...form, packageLpa: form.packageLpa === '' ? null : Number(form.packageLpa), offeredOn: form.offeredOn || null });
      setForm(empty); onAdded();
    } catch (err) { setError(err.fields ? Object.values(err.fields).join(', ') : err.message); } finally { setBusy(false); }
  }

  return (
    <form className="card stack" onSubmit={submit}>
      <h3>Record an offer</h3>
      <div className="row" style={{ gap: 10, flexWrap: 'wrap' }}>
        <div style={{ flex: 1, minWidth: 220 }}><label htmlFor="pE">Student email</label>
          <input id="pE" type="email" value={form.studentEmail} onChange={set('studentEmail')} required /></div>
        <div style={{ flex: 1, minWidth: 180 }}><label htmlFor="pC">Company</label>
          <input id="pC" value={form.company} onChange={set('company')} required maxLength={120} /></div>
      </div>
      <div className="row" style={{ gap: 10, flexWrap: 'wrap' }}>
        <div style={{ flex: 1, minWidth: 180 }}><label htmlFor="pR">Role (optional)</label>
          <input id="pR" value={form.jobRole} onChange={set('jobRole')} maxLength={120} /></div>
        <div><label htmlFor="pP">Package, LPA (optional)</label>
          <input id="pP" type="number" step="0.01" min="0" value={form.packageLpa} onChange={set('packageLpa')} /></div>
        <div><label htmlFor="pD">Offer date</label>
          <input id="pD" type="date" value={form.offeredOn} onChange={set('offeredOn')} /></div>
      </div>
      {error && <p className="err" role="alert">{error}</p>}
      <button className="btn" disabled={busy}>{busy ? 'Saving...' : 'Save offer'}</button>
    </form>
  );
}
