import { useState } from 'react';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import { useFetch } from './ui.jsx';

/**
 * A mentor (or the Admin) adds many students from a pasted list: "name, email, batch" per line.
 * Shows what happened to every line and lets the mentor save the temporary passwords as a file, because
 * the server shows them only this once.
 */
export default function BulkAdd({ onChanged }) {
  const { user } = useAuth();
  const depts = useFetch(() => (user.role === 'HOD' ? api.departments() : Promise.resolve([])), []);
  const [text, setText] = useState('');
  const [welcome, setWelcome] = useState(true);
  const [departmentId, setDepartmentId] = useState('');
  const [result, setResult] = useState(null);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  async function submit(e) {
    e.preventDefault();
    setError(''); setResult(null); setBusy(true);
    try {
      const r = await api.addMenteesBulk({ text, sendWelcome: welcome, departmentId: departmentId || null });
      setResult(r);
      if (r.created + r.linked > 0) onChanged();
      if (r.failed === 0) setText('');
    } catch (err) { setError(err.message); } finally { setBusy(false); }
  }

  function saveSheet() {
    const lines = ['Name,Email,Temporary password'];
    result.rows.filter((r) => r.status === 'created')
      .forEach((r) => lines.push([r.name, r.email, r.temporaryPassword].map((v) => `"${String(v).replace(/"/g, '""')}"`).join(',')));
    const url = URL.createObjectURL(new Blob([lines.join('\n')], { type: 'text/csv' }));
    const a = document.createElement('a');
    a.href = url; a.download = 'new-student-passwords.csv'; a.click();
    URL.revokeObjectURL(url);
  }

  return (
    <div className="stack">
      <form className="card stack" onSubmit={submit}>
        <h3>Add many students</h3>
        <p className="small muted">
          Paste one student per line: <b>name, email, batch</b> (batch is optional). You can paste columns straight from Excel. Up to 300 at a time.
        </p>
        <textarea rows={6} value={text} onChange={(e) => setText(e.target.value)} required
          placeholder={'Asha Rani, asha@jmit.ac.in, 2026\nBhavya Singh, bhavya@jmit.ac.in, 2026'} />
        {user.role === 'HOD' && (depts.data || []).length > 1 && (
          <div><label htmlFor="bDept">Department</label>
            <select id="bDept" value={departmentId} onChange={(e) => setDepartmentId(e.target.value)} required>
              <option value="">Choose a department</option>
              {depts.data.map((d) => <option key={d.id} value={d.id}>{d.code} - {d.name}</option>)}
            </select></div>
        )}
        <label className="row small" style={{ gap: 8 }}>
          <input type="checkbox" checked={welcome} onChange={(e) => setWelcome(e.target.checked)} />
          Email each new student their sign-in details
        </label>
        {error && <p className="err" role="alert">{error}</p>}
        <button className="btn" disabled={busy}>{busy ? 'Adding...' : 'Add these students'}</button>
      </form>
      {result && (
        <div className="card stack" role="status">
          <b>{result.created} created, {result.linked} linked, {result.failed} could not be added</b>
          {result.emailsQueued > 0 && <p className="small muted">{result.emailsQueued} welcome email(s) are being sent.</p>}
          {result.created > 0 && (
            <div>
              <p className="small">Temporary passwords are shown only now. Save them before you leave this page.</p>
              <button className="btn ghost small" type="button" onClick={saveSheet}>Save passwords as a file</button>
            </div>
          )}
          <div className="scroll">
            <table>
              <thead><tr><th>#</th><th>Student</th><th>Result</th></tr></thead>
              <tbody>
                {result.rows.map((r) => (
                  <tr key={r.line}>
                    <td className="num">{r.line}</td>
                    <td>{r.name || <span className="muted">no name</span>}<div className="small muted">{r.email}</div></td>
                    <td className="small">{r.status === 'failed' ? <span className="err">{r.message}</span>
                      : r.status === 'created' ? 'Created' : 'Linked to you'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
}
