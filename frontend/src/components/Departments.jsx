import { useState } from 'react';
import { api } from '../api.js';
import { Async, useFetch } from './ui.jsx';

/**
 * Admin only: the college's departments (create, rename, remove when empty) and a form to add a topic for a
 * department or for everyone. The server enforces who may do what; this screen only shows the controls.
 */
export default function Departments({ onChanged }) {
  const depts = useFetch(() => api.departments(), []);
  const topics = useFetch(() => api.adminTopics(), []);
  const [form, setForm] = useState({ code: '', name: '' });
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  async function add(e) {
    e.preventDefault();
    setError(''); setBusy(true);
    try {
      await api.createDepartment(form);
      setForm({ code: '', name: '' });
      depts.reload(); onChanged && onChanged();
    } catch (err) { setError(err.message); } finally { setBusy(false); }
  }
  async function rename(d) {
    const name = window.prompt(`New name for ${d.code}`, d.name);
    if (!name || name.trim() === d.name) return;
    try { await api.updateDepartment(d.id, { code: d.code, name: name.trim() }); depts.reload(); onChanged && onChanged(); }
    catch (e) { alert(e.message); }
  }
  async function remove(d) {
    if (!window.confirm(`Delete the empty department ${d.code}?`)) return;
    try { await api.deleteDepartment(d.id); depts.reload(); onChanged && onChanged(); } catch (e) { alert(e.message); }
  }

  return (
    <div className="stack">
      <div className="card stack">
        <h3>Departments</h3>
        <p className="small muted">Each department has its own HOD, mentors, students and technical topics. Soft-skills topics are shared by all.</p>
        <Async state={depts}>
          {(list) => (
            <div className="scroll">
              <table>
                <thead><tr><th>Code</th><th>Name</th><th>Students</th><th>Staff</th><th>Topics</th><th></th></tr></thead>
                <tbody>
                  {list.map((d) => (
                    <tr key={d.id}>
                      <td><b>{d.code}</b></td><td>{d.name}</td>
                      <td className="num">{d.students}</td><td className="num">{d.staff}</td><td className="num">{d.topics}</td>
                      <td><div className="row" style={{ gap: 6 }}>
                        <button className="btn ghost small" onClick={() => rename(d)}>Rename</button>
                        <button className="btn ghost small" onClick={() => remove(d)}>Delete</button>
                      </div></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Async>
        <form className="stack" onSubmit={add}>
          <div className="row" style={{ gap: 10, flexWrap: 'wrap' }}>
            <div><label htmlFor="dCode">Code</label>
              <input id="dCode" value={form.code} onChange={(e) => setForm({ ...form, code: e.target.value })} required maxLength={20} placeholder="e.g. BBA" /></div>
            <div style={{ flex: 1, minWidth: 200 }}><label htmlFor="dName">Name</label>
              <input id="dName" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required maxLength={100} placeholder="e.g. Business Administration" /></div>
          </div>
          {error && <p className="err" role="alert">{error}</p>}
          <button className="btn" disabled={busy}>{busy ? 'Adding...' : 'Add department'}</button>
        </form>
      </div>
      <TopicForm depts={depts.data || []} topics={topics} />
    </div>
  );
}

function TopicForm({ depts, topics }) {
  const [form, setForm] = useState({ code: '', name: '', track: 'TECHNICAL', blurb: '', departmentId: '' });
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });
  async function submit(e) {
    e.preventDefault();
    setError(''); setBusy(true);
    try {
      await api.createTopic({ ...form, departmentId: form.departmentId || null });
      setForm({ code: '', name: '', track: 'TECHNICAL', blurb: '', departmentId: '' });
      topics.reload();
    } catch (err) { setError(err.message); } finally { setBusy(false); }
  }
  return (
    <form className="card stack" onSubmit={submit}>
      <h3>Add a topic</h3>
      <p className="small muted">Add questions, notes and videos to it afterwards from Questions and Video lessons.</p>
      <div className="row" style={{ gap: 10, flexWrap: 'wrap' }}>
        <div><label htmlFor="tCode">Code</label>
          <input id="tCode" value={form.code} onChange={set('code')} required maxLength={40} placeholder="lower-case, e.g. marketing" /></div>
        <div style={{ flex: 1, minWidth: 200 }}><label htmlFor="tName">Name</label>
          <input id="tName" value={form.name} onChange={set('name')} required maxLength={100} /></div>
      </div>
      <div className="row" style={{ gap: 10, flexWrap: 'wrap' }}>
        <div><label htmlFor="tTrack">Track</label>
          <select id="tTrack" value={form.track} onChange={set('track')}>
            <option value="TECHNICAL">Technical (subject skills)</option>
            <option value="SOFT_SKILLS">Non-technical (soft skills)</option>
          </select></div>
        <div><label htmlFor="tDept">For</label>
          <select id="tDept" value={form.departmentId} onChange={set('departmentId')}>
            <option value="">Every department</option>
            {depts.map((d) => <option key={d.id} value={d.id}>{d.code} only</option>)}
          </select></div>
      </div>
      <div><label htmlFor="tBlurb">One-line description (optional)</label>
        <input id="tBlurb" value={form.blurb} onChange={set('blurb')} maxLength={300} /></div>
      {error && <p className="err" role="alert">{error}</p>}
      <button className="btn" disabled={busy}>{busy ? 'Adding...' : 'Add topic'}</button>
    </form>
  );
}
