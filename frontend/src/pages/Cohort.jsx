import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import { Async, BandPill, Bar, useFetch } from '../components/ui.jsx';
import TempPassword from '../components/TempPassword.jsx';
import Pending from '../components/Pending.jsx';
import EditAccount from '../components/EditAccount.jsx';
import { fmtMinutes, fmtWhen } from '../components/format.js';
import Insights from '../components/Insights.jsx';
import BulkAdd from '../components/BulkAdd.jsx';

/**
 * Band counts, weakest topics and a filterable student table.
 * Mentor screen (default): only my own mentees, with a form to add a mentee and a Remove button.
 * Department screen (dept, HOD only): everyone, a mentor filter, and a menu to assign each student to a mentor.
 */
export default function Cohort({ dept = false, mentors = [], departmentId = '' }) {
  const [filters, setFilters] = useState({ band: '', batch: '', sort: 'readiness_desc', scope: '', inactive: '', search: '', page: 0 });
  const PAGE_SIZE = 50; // the server sends one page at a time, so 5,000 students stay fast
  const [searchText, setSearchText] = useState(''); // typed text; applied after a short pause
  const [reset, setReset] = useState(null);
  const [editing, setEditing] = useState(null);
  const load = () => (dept
    ? api.hodCohort({
      departmentId, band: filters.band, batch: filters.batch, sort: filters.sort,
      search: filters.search, inactive: filters.inactive, page: filters.page, size: PAGE_SIZE,
      unassigned: filters.scope === 'none', mentorId: filters.scope && filters.scope !== 'none' ? filters.scope : '',
    })
    : api.cohort({ ...filters, size: PAGE_SIZE }));
  const state = useFetch(load, [dept, departmentId, filters.band, filters.batch, filters.sort, filters.scope, filters.search, filters.inactive, filters.page]);

  async function removeMentee(s) {
    if (!window.confirm(`Stop mentoring ${s.name}? They keep their account and scores.`)) return;
    try { await api.removeMentee(s.id); state.reload(); } catch (e) { alert(e.message); }
  }
  async function resetPw(s) {
    if (!window.confirm(`Reset the password for ${s.name}? Their current password stops working.`)) return;
    try {
      const r = await (dept ? api.hodResetPassword(s.id) : api.resetMenteePassword(s.id));
      setReset({ email: r.email, password: r.temporaryPassword });
    } catch (e) { alert(e.message); }
  }
  async function downloadCsv() {
    const q = new URLSearchParams();
    if (filters.band) q.set('band', filters.band);
    if (filters.batch) q.set('batch', filters.batch);
    if (filters.sort) q.set('sort', filters.sort);
    if (dept && departmentId) q.set('departmentId', departmentId);
    if (dept && filters.scope === 'none') q.set('unassigned', 'true');
    if (dept && filters.scope && filters.scope !== 'none') q.set('mentorId', filters.scope);
    const s = q.toString();
    try {
      await api.downloadCsv(`${dept ? '/hod/cohort.csv' : '/faculty/cohort.csv'}${s ? `?${s}` : ''}`,
        dept ? 'department.csv' : 'my-mentees.csv');
    } catch (e) { alert(e.message); }
  }
  async function remind(s) {
    try {
      const r = await api.nudge(s.id, dept);
      const wa = { sent: 'WhatsApp sent.', failed: 'WhatsApp failed.', 'not-configured': 'WhatsApp is not set up.',
        'not-opted-in': 'No WhatsApp (the student has not opted in).' }[r.whatsapp];
      alert(`Reminder requested by email. ${wa}`);
    } catch (e) { alert(e.message); }
  }
  async function deleteMentee(s) {
    if (!window.confirm(`Permanently delete ${s.name} and all their quiz history? This cannot be undone.`)) return;
    try { await api.deleteMentee(s.id); state.reload(); } catch (e) { alert(e.message); }
  }
  async function deleteStudent(s) {
    if (!window.confirm(`Permanently delete ${s.name} and all their quiz history? This cannot be undone.`)) return;
    try { await api.hodDeleteStudent(s.id); state.reload(); } catch (e) { alert(e.message); }
  }
  async function assign(s, mentorId) {
    try { await api.hodAssign(s.id, mentorId); state.reload(); } catch (e) { alert(e.message); }
  }

  // Wait until typing pauses before asking the server, so each keystroke does not trigger a search.
  useEffect(() => {
    const id = setTimeout(() => setFilters((f) => (f.search === searchText ? f : { ...f, search: searchText, page: 0 })), 350);
    return () => clearTimeout(id);
  }, [searchText]);

  // Changing any filter goes back to the first page.
  const set = (key) => (e) => setFilters((f) => ({ ...f, [key]: e.target.value, page: 0 }));

  return (
    <Async state={state}>
      {(c) => (
        <div className="stack">
          <div>
            <h2>{dept ? 'Department overview' : 'My mentees'}</h2>
            <p className="muted">
              {dept ? 'Latest quiz scores of every registered student.' : 'Latest quiz scores of the students you mentor.'}
            </p>
          </div>
          <Pending dept={dept} onChanged={state.reload} />

          {!dept && <FollowUps />}
          {!dept && <AddMentee onChanged={state.reload} />}
          {!dept && <BulkAdd onChanged={state.reload} />}

          <Insights c={c} onRemind={remind} />

          <div className="card stack">
            <h3>Where the group is weakest</h3>
            <p className="small muted">Average score by topic, weakest first. Averaged over students who have tried it.</p>
            {c.weakestTopicsFirst.map((t) => (
              <div className="topic" key={t.code}>
                <div className="t"><span>{t.name}</span><span className="num">{t.averagePercent}%</span></div>
                <Bar percent={t.averagePercent} />
              </div>
            ))}
          </div>

          {editing && <EditAccount person={{ ...editing, isStudent: true }}
            onSave={(b) => (dept ? api.hodEditUser(editing.id, b) : api.editMentee(editing.id, b))}
            onClose={() => setEditing(null)} onSaved={() => { setEditing(null); state.reload(); }} />}
          {reset && <TempPassword title="Password reset" email={reset.email} password={reset.password} onClose={() => setReset(null)} />}
          <div className="card stack">
            <div className="row between">
              <h3>Students</h3>
              <div className="row wrapRow">
                {dept && (
                  <>
                    <label className="small" htmlFor="fScope" style={{ margin: 0 }}>Group</label>
                    <select id="fScope" value={filters.scope} onChange={set('scope')}>
                      <option value="">Everyone</option>
                      <option value="none">No mentor yet</option>
                      {mentors.map((m) => <option key={m.id} value={m.id}>{m.name}</option>)}
                    </select>
                  </>
                )}
                <label className="small" htmlFor="fBatch" style={{ margin: 0 }}>Batch</label>
                <select id="fBatch" value={filters.batch} onChange={set('batch')}>
                  <option value="">All</option>
                  {(c.batches || []).map((b) => <option key={b} value={b}>{b}</option>)}
                </select>
                <label className="small" htmlFor="fBand" style={{ margin: 0 }}>Show</label>
                <select id="fBand" value={filters.band} onChange={set('band')}>
                  <option value="">Everyone</option>
                  <option value="INTERVIEW_READY">Interview-ready</option>
                  <option value="BUILDING">Building</option>
                  <option value="GETTING_STARTED">Getting started</option>
                </select>
                <label className="small" htmlFor="fInact" style={{ margin: 0 }}>Activity</label>
                <select id="fInact" value={filters.inactive} onChange={set('inactive')}>
                  <option value="">Everyone</option>
                  <option value="7">Not active for 7+ days</option>
                  <option value="14">Not active for 14+ days</option>
                  <option value="never">Never logged in</option>
                </select>
                <label className="small" htmlFor="fSort" style={{ margin: 0 }}>Sort</label>
                <select id="fSort" value={filters.sort} onChange={set('sort')}>
                  <option value="readiness_desc">Readiness, high first</option>
                  <option value="readiness_asc">Readiness, low first</option>
                  <option value="name">Name</option>
                </select>
                <label className="small" htmlFor="fSearch" style={{ margin: 0 }}>Find</label>
                <input id="fSearch" type="search" placeholder="Name or email" value={searchText}
                  onChange={(e) => setSearchText(e.target.value)} style={{ width: 170 }} />
                <button className="btn ghost small" onClick={downloadCsv}>Download CSV</button>
              </div>
            </div>
            <div className="scroll">
              <table>
                <thead>
                  <tr><th>Student</th><th>Batch</th><th>Technical</th><th>Non-technical</th><th>Readiness</th><th>Topics tried</th><th>Status</th><th>Last login</th><th>Time in app</th><th>{dept ? 'Mentor' : ''}</th></tr>
                </thead>
                <tbody>
                  {c.students.length === 0 && <tr><td colSpan="10" className="muted">{dept ? 'No students match this filter.' : 'No mentees yet. Add one above using their email.'}</td></tr>}
                  {c.students.map((s) => (
                    <tr key={s.id}>
                      <td><Link to={`/student/${s.id}`}>{s.name}</Link><div className="small muted">{s.email}</div></td>
                      <td>{s.batch || <span className="muted">none</span>}</td>
                      <td className="num">{s.technicalPercent}%</td>
                      <td className="num">{s.softSkillsPercent}%</td>
                      <td className="num">{s.readiness}</td>
                      <td className="num">{s.topicsTried} / {c.weakestTopicsFirst.length}</td>
                      <td><BandPill band={s.band} /></td>
                      <td className="small">{fmtWhen(s.lastLoginAt)}<div className="muted">{s.loginCount} {s.loginCount === 1 ? "login" : "logins"}</div>
                        {s.inactiveDays == null ? <span className="pill bad">Never logged in</span>
                          : s.inactiveDays >= 7 ? <span className="pill warn">Inactive {s.inactiveDays} days</span> : null}</td>
                      <td className="num">{fmtMinutes(s.minutesSpent)}</td>
                      <td>
                        {dept ? (
                          <select aria-label={`Mentor for ${s.name}`} value={s.mentorId || ''}
                            onChange={(e) => assign(s, e.target.value)}>
                            <option value="">No mentor</option>
                            {mentors.map((m) => <option key={m.id} value={m.id}>{m.name}</option>)}
                          </select>
                        ) : (
                          <button className="btn ghost small" onClick={() => removeMentee(s)}>Remove</button>
                        )}
                        <div className="row" style={{ gap: 6, marginTop: 6 }}>
                          <button className="btn ghost small" onClick={() => remind(s)}>Remind</button>
                          <button className="btn ghost small" onClick={() => resetPw(s)}>Reset password</button>
                          <button className="btn ghost small" onClick={() => setEditing(s)}>Edit</button>
                          <button className="btn ghost small" onClick={() => (dept ? deleteStudent(s) : deleteMentee(s))}>Delete</button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <Pager total={c.total} page={c.page} size={c.size || PAGE_SIZE}
              onPage={(p) => setFilters((f) => ({ ...f, page: p }))} />
          </div>
        </div>
      )}
    </Async>
  );
}

/** A mentor adds a mentee by email. If the student has no account yet, a name creates one with a temporary password. */
function AddMentee({ onChanged }) {
  const { user } = useAuth();
  const depts = useFetch(() => (user.role === 'HOD' ? api.departments() : Promise.resolve([])), []);
  const [form, setForm] = useState({ email: '', name: '', batch: '', departmentId: '' });
  const [needName, setNeedName] = useState(false);
  const [error, setError] = useState('');
  const [created, setCreated] = useState(null);
  const [busy, setBusy] = useState(false);
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  async function submit(e) {
    e.preventDefault();
    setError(''); setBusy(true);
    try {
      const r = await api.addMentee(form);
      if (r.created) setCreated({ email: r.email, password: r.temporaryPassword });
      setForm({ email: '', name: '', batch: '', departmentId: '' }); setNeedName(false);
      onChanged();
    } catch (err) {
      setError(err.message);
      if (err.status === 400 && /no account yet/i.test(err.message)) setNeedName(true);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="stack">
      <form className="card stack" onSubmit={submit}>
        <h3>Add a mentee</h3>
        <p className="small muted">
          Enter the student's email. If they already have an account they are linked to you; otherwise enter their name and a new account is created for them.
          If not, add their name and an account is created for them.
        </p>
        <div>
          <label htmlFor="mEmail">Student email</label>
          <input type="text" id="mEmail" value={form.email} onChange={set('email')} required />
        </div>
        {needName && (
          <>
            <div>
              <label htmlFor="mName">Student name</label>
              <input type="text" id="mName" value={form.name} onChange={set('name')} required maxLength={100} />
            </div>
            <div>
              <label htmlFor="mBatch">Batch (optional)</label>
              <input type="text" id="mBatch" value={form.batch} onChange={set('batch')} maxLength={40} placeholder="e.g. 2023-26" />
            </div>
            {user.role === 'HOD' && (depts.data || []).length > 1 && (
              <div>
                <label htmlFor="mDept">Department</label>
                <select id="mDept" value={form.departmentId} onChange={set('departmentId')} required>
                  <option value="">Choose a department</option>
                  {depts.data.map((d) => <option key={d.id} value={d.id}>{d.code} - {d.name}</option>)}
                </select>
              </div>
            )}
          </>
        )}
        {error && <p className="err" role="alert">{error}</p>}
        <button className="btn" disabled={busy}>{busy ? 'Adding...' : needName ? 'Create account and add' : 'Add mentee'}</button>
      </form>
      {created && <TempPassword email={created.email} password={created.password} onClose={() => setCreated(null)} />}
    </div>
  );
}

/** Applies the "Activity" filter in the browser: the list is already small (one mentor's students). */

/** Follow-ups the mentor set for themselves that are due today or are overdue. */
function FollowUps() {
  const state = useFetch(() => api.followUps(), []);
  if (!state.data || state.data.length === 0) return null;
  return (
    <div className="card stack" role="status">
      <h3>Follow-ups due</h3>
      {state.data.map((f) => (
        <div key={f.noteId} className="small">
          <Link to={`/student/${f.studentId}`}>{f.studentName}</Link>
          <span className="muted"> (due {f.followUpOn}): </span>{f.text}
        </div>
      ))}
    </div>
  );
}

/** "Showing 51-100 of 4,980" with Previous and Next. Hidden when everything fits on one page. */
function Pager({ total, page, size, onPage }) {
  if (total <= size) return <p className="small muted">{total} {total === 1 ? 'student' : 'students'}</p>;
  const first = page * size + 1;
  const last = Math.min((page + 1) * size, total);
  return (
    <div className="row between">
      <span className="small muted">Showing {first}-{last} of {total.toLocaleString()}</span>
      <div className="row" style={{ gap: 6 }}>
        <button className="btn ghost small" disabled={page === 0} onClick={() => onPage(page - 1)}>Previous</button>
        <button className="btn ghost small" disabled={last >= total} onClick={() => onPage(page + 1)}>Next</button>
      </div>
    </div>
  );
}
