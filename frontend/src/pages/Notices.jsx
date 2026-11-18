import { useState } from 'react';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import { Async, useFetch } from '../components/ui.jsx';
import { fmtWhen } from '../components/format.js';
import { parseNotice } from '../components/parseNotice.js';

const EMPTY = { title: '', company: '', roleTitle: '', details: '', eligibility: '', driveDate: '', lastDate: '',
  applyLink: '', targetBatch: '', departmentId: '', pinned: false, emailStudents: false };

/** Turns the form into what the server expects: empty dates become null. */
const clean = (f) => ({ ...f, driveDate: f.driveDate || null, lastDate: f.lastDate || null, departmentId: f.departmentId || null });

/**
 * The placement notice board. Everyone logged in reads it; only the Admin ("HOD" role) and the HOD ("VIEWER" role)
 * see the form and the manage buttons. Opening the page marks everything as seen, which clears the menu badge.
 */
export default function Notices() {
  const { user } = useAuth();
  const depts = useFetch(() => (user.role === 'HOD' ? api.departments() : Promise.resolve([])), []);
  const canPost = user.role === 'HOD' || user.role === 'VIEWER';
  const state = useFetch(async () => {
    const board = await api.notices();
    api.noticesSeen().catch(() => {});
    return board;
  }, []);
  const [form, setForm] = useState(null);       // null = form closed
  const [editing, setEditing] = useState(null); // id being edited
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');
  const [paste, setPaste] = useState('');     // text of a company email pasted to auto-fill the form
  const [fillNote, setFillNote] = useState('');
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.type === 'checkbox' ? e.target.checked : e.target.value });

  const open = (n) => {
    setMsg(''); setErr('');
    setEditing(n ? n.id : null);
    setPaste(''); setFillNote('');
    setForm(n ? { ...EMPTY, ...n, roleTitle: n.roleTitle || '', eligibility: n.eligibility || '', driveDate: n.driveDate || '',
      lastDate: n.lastDate || '', applyLink: n.applyLink || '', targetBatch: n.targetBatch || '',
      departmentId: String(((depts.data || []).find((d) => d.code === n.department) || {}).id || '') } : { ...EMPTY });
  };

  /** Reads the pasted email and fills the form. The person still checks every field before posting. */
  const autofill = (text = paste) => {
    const { fields, found, missing } = parseNotice(text);
    if (!found.length) { setFillNote('Could not find anything in that text. Please fill the form by hand.'); return; }
    setForm((f) => ({ ...f, ...fields }));
    setFillNote(`Filled: ${found.join(', ')}.${missing.length ? ` Please add: ${missing.join(', ')}.` : ''} Check every field before posting.`);
  };

  const submit = async (e) => {
    e.preventDefault();
    setErr(''); setMsg('');
    try {
      if (editing) {
        await api.updateNotice(editing, clean(form));
        setMsg('Notice updated.');
      } else {
        const r = await api.postNotice(clean(form));
        setMsg(r.emailed > 0 ? `Notice posted. Emailing ${r.emailed} student(s) now.` : 'Notice posted.');
      }
      setForm(null); setEditing(null);
      state.reload();
    } catch (ex) { setErr(ex.message); }
  };

  const act = async (fn, ok) => {
    setErr(''); setMsg('');
    try { await fn(); setMsg(ok); state.reload(); } catch (ex) { setErr(ex.message); }
  };

  return (
    <div className="stack">
      <div className="row between">
        <div>
          <h2>Placement notices</h2>
          <p className="muted small">Companies hiring, drive dates and last dates to apply. Newest and pinned notices come first.</p>
        </div>
        {canPost && !form && <button className="btn" onClick={() => open(null)}>Post a notice</button>}
      </div>
      {msg && <p role="status" className="ok">{msg}</p>}
      {err && <p role="alert">{err}</p>}

      {form && (
        <form className="card stack" onSubmit={submit}>
          <h3>{editing ? 'Edit notice' : 'New notice'}</h3>
          {!editing && (
            <div className="stack" style={{ background: 'var(--surface-2, #f4f6f8)', padding: 12, borderRadius: 8 }}>
              <label htmlFor="nPaste"><b>Quick fill:</b> paste the company's email here and the form fills by itself</label>
              <textarea id="nPaste" rows={4} value={paste} onChange={(e) => setPaste(e.target.value)}
                onPaste={(e) => {
                  // fill the form the moment text is pasted, without another click
                  const text = e.clipboardData && e.clipboardData.getData('text');
                  if (text) { e.preventDefault(); setPaste(text); autofill(text); }
                }}
                placeholder="Copy the whole email from Gmail and paste it here" />
              <div className="row">
                <button type="button" className="btn light small" onClick={() => autofill()} disabled={!paste.trim()}>Auto-fill the form</button>
                {paste && <button type="button" className="btn ghost small" onClick={() => { setPaste(''); setFillNote(''); }}>Clear</button>}
              </div>
              {fillNote && <p className="small" role="status">{fillNote}</p>}
            </div>
          )}
          <label htmlFor="nT">Title</label>
          <input id="nT" value={form.title} onChange={set('title')} maxLength={150} required placeholder="Campus drive: Acme Tech" />
          <div className="row">
            <div style={{ flex: 1, minWidth: 160 }}>
              <label htmlFor="nC">Company</label>
              <input id="nC" value={form.company} onChange={set('company')} maxLength={100} required />
            </div>
            <div style={{ flex: 1, minWidth: 160 }}>
              <label htmlFor="nR">Role (optional)</label>
              <input id="nR" value={form.roleTitle} onChange={set('roleTitle')} maxLength={100} placeholder="Junior Java Developer" />
            </div>
          </div>
          <label htmlFor="nD">Details</label>
          <textarea id="nD" rows={5} value={form.details} onChange={set('details')} maxLength={4000} required />
          <label htmlFor="nE">Who can apply (optional)</label>
          <input id="nE" value={form.eligibility} onChange={set('eligibility')} maxLength={500} placeholder="Final year, 60% and above" />
          <div className="row">
            <div><label htmlFor="nDD">Drive date</label><input id="nDD" type="date" value={form.driveDate} onChange={set('driveDate')} /></div>
            <div><label htmlFor="nLD">Apply by</label><input id="nLD" type="date" value={form.lastDate} onChange={set('lastDate')} /></div>
          </div>
          <label htmlFor="nL">Apply or read-more link (optional)</label>
          <input id="nL" type="url" value={form.applyLink} onChange={set('applyLink')} maxLength={300} placeholder="https://" />
          <label htmlFor="nB">Only for batch (optional)</label>
          <input id="nB" value={form.targetBatch} onChange={set('targetBatch')} maxLength={40} placeholder="Leave empty for all students" />
          {user.role === 'HOD' && (depts.data || []).length > 1 && (
            <>
              <label htmlFor="nD">For department</label>
              <select id="nD" value={form.departmentId} onChange={set('departmentId')}>
                <option value="">Every department</option>
                {depts.data.map((d) => <option key={d.id} value={d.id}>{d.code} only</option>)}
              </select>
            </>
          )}
          <label className="row small" style={{ gap: 8 }}>
            <input type="checkbox" checked={form.pinned} onChange={set('pinned')} /> Pin to the top
          </label>
          {!editing && (
            <label className="row small" style={{ gap: 8 }}>
              <input type="checkbox" checked={form.emailStudents} onChange={set('emailStudents')} /> Also email the students who can see this notice
            </label>
          )}
          <div className="row">
            <button className="btn" type="submit">{editing ? 'Save changes' : 'Post notice'}</button>
            <button className="btn light" type="button" onClick={() => { setForm(null); setEditing(null); }}>Cancel</button>
          </div>
        </form>
      )}

      <Async state={state}>
        {(board) => board.notices.length === 0
          ? <div className="card"><p className="muted">No notices yet. They will appear here when a company announces a drive.</p></div>
          : board.notices.map((n) => (
            <article key={n.id} className="card stack" style={n.closed ? { opacity: 0.65 } : undefined}>
              <div className="row between">
                <h3 style={{ margin: 0 }}>{n.title}</h3>
                <div className="row" style={{ gap: 6 }}>
                  {n.pinned && <span className="pill plain">Pinned</span>}
                  {n.isNew && <span className="pill">New</span>}
                  {n.closed && <span className="pill plain">Closed</span>}
                  {!n.closed && n.deadlinePassed && <span className="pill plain">Deadline passed</span>}
                </div>
              </div>
              <p className="small"><b>{n.company}</b>{n.roleTitle ? ` · ${n.roleTitle}` : ''}{n.targetBatch ? ` · Batch ${n.targetBatch}` : ''}{n.department ? ` · ${n.department} only` : ''}</p>
              <p style={{ whiteSpace: 'pre-wrap' }}>{n.details}</p>
              {n.eligibility && <p className="small"><b>Who can apply:</b> {n.eligibility}</p>}
              <p className="small muted">
                {n.driveDate && <>Drive: {n.driveDate} · </>}
                {n.lastDate && <>Apply by: {n.lastDate} · </>}
                Posted by {n.postedBy}, {fmtWhen(n.createdAt)}
              </p>
              {n.applyLink && (
                <div><a className="btn small" href={n.applyLink} target="_blank" rel="noopener noreferrer">Apply / read more</a></div>
              )}
              {canPost && (
                <div className="row">
                  <button className="btn light small" onClick={() => open(n)}>Edit</button>
                  <button className="btn light small" onClick={() => act(() => api.closeNotice(n.id, !n.closed), n.closed ? 'Notice reopened.' : 'Notice closed.')}>
                    {n.closed ? 'Reopen' : 'Close'}
                  </button>
                  <button className="btn light small" onClick={() => { if (window.confirm('Delete this notice permanently?')) act(() => api.deleteNotice(n.id), 'Notice deleted.'); }}>Delete</button>
                </div>
              )}
            </article>
          ))}
      </Async>
    </div>
  );
}
