import { useState } from 'react';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import { Async, useFetch } from '../components/ui.jsx';
import TempPassword from '../components/TempPassword.jsx';
import Cohort from './Cohort.jsx';
import EditAccount from '../components/EditAccount.jsx';
import { MentorCompare } from '../components/Insights.jsx';
import Departments from '../components/Departments.jsx';
import { fmtMinutes, fmtWhen } from '../components/format.js';

/** Head of department: mentors and their groups, creating mentors, and the whole department's students. */
export default function Hod() {
  const { user } = useAuth();
  const isAdmin = user.role === 'HOD'; // the HOD runs mentors and students; only the Admin also manages HODs
  const depts = useFetch(() => api.departments(), []);
  const [deptId, setDeptId] = useState('');   // the Admin can narrow every list to one department
  const mentors = useFetch(() => api.hodMentors(deptId), [deptId]);
  const deptList = depts.data || [];
  return (
    <Async state={mentors}>
      {(list) => (
        <div className="stack">
          <div>
            <h2>{isAdmin ? 'College' : (deptList[0] ? `${deptList[0].code} department` : 'Department')}</h2>
            <p className="muted small">Mentors, their groups and every student{isAdmin ? '' : ' of your department'}. Create accounts, approve any waiting requests, assign students and manage accounts here.</p>
            {isAdmin && deptList.length > 1 && (
              <div style={{ marginTop: 8 }}>
                <label htmlFor="deptPick">Show</label>
                <select id="deptPick" value={deptId} onChange={(e) => setDeptId(e.target.value)}>
                  <option value="">All departments</option>
                  {deptList.map((d) => <option key={d.id} value={d.id}>{d.code} - {d.name}</option>)}
                </select>
              </div>
            )}
          </div>
          <MentorCompare list={list} />
          <MentorTable list={list} isAdmin={isAdmin} depts={deptList} onChanged={mentors.reload} />
          <CreateMentor isAdmin={isAdmin} depts={deptList} defaultDept={deptId} onCreated={mentors.reload} />
          <Cohort dept mentors={list} departmentId={deptId} />
          {isAdmin && <Departments onChanged={() => { depts.reload(); mentors.reload(); }} />}
        </div>
      )}
    </Async>
  );
}

function MentorTable({ list, isAdmin, depts, onChanged }) {
  const { user } = useAuth();
  const [reset, setReset] = useState(null);
  const [editing, setEditing] = useState(null);
  async function remove(m) {
    if (!window.confirm(`Delete ${m.name}? Their ${m.menteeCount} mentee(s) stay and become unassigned. This cannot be undone.`)) return;
    try { await api.hodDeleteMentor(m.id); onChanged(); } catch (e) { alert(e.message); }
  }
  async function toggleAdmin(m) {
    const making = m.role !== 'VIEWER';
    const ask = making
      ? `Make ${m.name} a department admin (HOD)? They will manage mentors and students of the department. Any students they mentor become unassigned.`
      : `Make ${m.name} a mentor again?`;
    if (!window.confirm(ask)) return;
    try { await api.setDepartmentAdmin(m.id, making); onChanged(); } catch (e) { alert(e.message); }
  }
  async function move(m, departmentId) {
    if (!departmentId) return;
    if (!window.confirm(`Move ${m.name} to another department? Their students there become unassigned.`)) return;
    try { await api.moveDepartment(m.id, Number(departmentId)); onChanged(); } catch (e) { alert(e.message); }
  }
  async function resetPw(m) {
    if (!window.confirm(`Reset the password for ${m.name}?`)) return;
    try { const r = await api.hodResetPassword(m.id); setReset({ email: r.email, password: r.temporaryPassword }); }
    catch (e) { alert(e.message); }
  }
  return (
    <div className="card stack">
      <h3>Mentors</h3>
      {editing && <EditAccount person={editing} onSave={(b) => api.hodEditUser(editing.id, b)}
        onClose={() => setEditing(null)} onSaved={() => { setEditing(null); onChanged(); }} />}
      {reset && <TempPassword title="Password reset" email={reset.email} password={reset.password} onClose={() => setReset(null)} />}
      <div className="scroll">
        <table>
          <thead><tr><th>Mentor</th>{isAdmin && <th>Dept</th>}<th>Mentees</th><th>Average readiness</th><th>Getting started</th><th>Last login</th><th>Time in app</th><th></th></tr></thead>
          <tbody>
            {list.map((m) => (
              <tr key={m.id}>
                <td>{m.name}{m.role === 'HOD' && <span className="pill plain" style={{ marginLeft: 8 }}>Super Admin</span>}{m.role === 'VIEWER' && <span className="pill plain" style={{ marginLeft: 8 }}>Dept Admin</span>}
                  <div className="small muted">{m.email}</div></td>
                {isAdmin && <td>{m.department || <span className="muted">-</span>}</td>}
                <td className="num">{m.menteeCount}</td>
                <td className="num">{m.menteeCount ? m.averageReadiness : '-'}</td>
                <td className="num">{m.gettingStartedCount}</td>
                <td className="small">{fmtWhen(m.lastLoginAt)}<div className="muted">{m.loginCount} {m.loginCount === 1 ? "login" : "logins"}</div></td>
                <td className="num">{fmtMinutes(m.minutesSpent)}</td>
                <td>{m.role !== 'HOD' && (isAdmin || m.role === 'FACULTY') && (
                  <div className="row" style={{ gap: 6 }}>
                    <button className="btn ghost small" onClick={() => setEditing(m)}>Edit</button>
                    {m.role !== 'HOD' && m.id !== user.id && (
                      <button className="btn ghost small" onClick={() => toggleAdmin(m)}>
                        {m.role === 'VIEWER' ? 'Make mentor' : 'Make dept admin'}
                      </button>)}
                    {isAdmin && depts.length > 1 && (
                      <select aria-label={`Department of ${m.name}`} value="" onChange={(e) => move(m, e.target.value)}>
                        <option value="">Move to...</option>
                        {depts.filter((d) => d.code !== m.department).map((d) => <option key={d.id} value={d.id}>{d.code}</option>)}
                      </select>)}
                    <button className="btn ghost small" onClick={() => resetPw(m)}>Reset password</button>
                    {m.id !== user.id && <button className="btn ghost small" onClick={() => remove(m)}>Delete</button>}
                  </div>)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

function CreateMentor({ onCreated, isAdmin, depts, defaultDept }) {
  const [form, setForm] = useState({ name: '', email: '', viewOnly: false, departmentId: '' });
  const [error, setError] = useState('');
  const [created, setCreated] = useState(null);
  const [busy, setBusy] = useState(false);
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  async function submit(e) {
    e.preventDefault();
    setError(''); setBusy(true);
    try {
      const r = await api.hodCreateMentor({ ...form, departmentId: form.departmentId || defaultDept || null });
      setCreated({ email: r.email, password: r.temporaryPassword });
      setForm({ name: '', email: '', viewOnly: false, departmentId: '' });
      onCreated();
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="stack">
      <form className="card stack" onSubmit={submit}>
        <h3>{isAdmin ? 'Add a mentor or an HOD' : 'Add a mentor'}</h3>
        <div>
          <label htmlFor="hName">Name</label>
          <input type="text" id="hName" value={form.name} onChange={set('name')} required maxLength={100} />
        </div>
        <div>
          <label htmlFor="hEmail">Email</label>
          <input type="text" id="hEmail" value={form.email} onChange={set('email')} required />
        </div>
        {isAdmin && depts.length > 1 && <div>
          <label htmlFor="hDept">Department</label>
          <select id="hDept" value={form.departmentId || defaultDept} onChange={set('departmentId')} required>
            <option value="">Choose a department</option>
            {depts.map((d) => <option key={d.id} value={d.id}>{d.code} - {d.name}</option>)}
          </select>
        </div>}
        {isAdmin && <div>
          <label htmlFor="hType">Account type</label>
          <select id="hType" value={form.viewOnly ? 'view' : 'mentor'} onChange={(e) => setForm({ ...form, viewOnly: e.target.value === 'view' })}>
            <option value="mentor">Mentor (manages their own students)</option>
            <option value="view">HOD (manages all mentors and students)</option>
          </select>
        </div>}
        {error && <p className="err" role="alert">{error}</p>}
        <button className="btn" disabled={busy}>{busy ? 'Creating...' : form.viewOnly ? 'Create HOD account' : 'Create mentor account'}</button>
      </form>
      {created && <TempPassword email={created.email} password={created.password} onClose={() => setCreated(null)} />}
    </div>
  );
}
