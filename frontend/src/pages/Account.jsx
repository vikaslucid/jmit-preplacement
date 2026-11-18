import { useState } from 'react';
import InstallApp from '../components/InstallApp.jsx';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import { Async, useFetch } from '../components/ui.jsx';
import { fmtMinutes, fmtWhen } from '../components/format.js';
import { MinutesChart, ScoreHistory } from '../components/Charts.jsx';

/** Lets any signed-in user change their own password. */
export default function Account() {
  const { user, logout } = useAuth();
  const [form, setForm] = useState({ current: '', next: '' });
  const [msg, setMsg] = useState({ ok: false, text: '' });
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  async function submit(e) {
    e.preventDefault();
    setMsg({ ok: false, text: '' });
    try {
      await api.changePassword(form.current, form.next);
      setForm({ current: '', next: '' });
      setMsg({ ok: true, text: 'Password changed.' });
    } catch (err) {
      setMsg({ ok: false, text: err.fields?.newPassword ? `New password ${err.fields.newPassword}` : err.message });
    }
  }

  return (
    <div className="stack">
      <h2>Your account</h2>
      <p className="muted small">{user.name} &middot; {user.email}</p>
      <InstallApp />
      <Usage />
      {user.role === 'STUDENT' && <MyProgress />}
      <form className="card stack" onSubmit={submit}>
        <h3>Change password</h3>
        <div>
          <label htmlFor="pwCur">Current password</label>
          <input type="password" id="pwCur" value={form.current} onChange={set('current')} required autoComplete="current-password" />
        </div>
        <div>
          <label htmlFor="pwNew">New password (at least 8 characters)</label>
          <input type="password" id="pwNew" value={form.next} onChange={set('next')} required minLength={8} autoComplete="new-password" />
        </div>
        {msg.text && <p className={msg.ok ? 'small' : 'err'} role="alert">{msg.text}</p>}
        <button className="btn">Change password</button>
      </form>
      {user.role === 'STUDENT' && <Reminders />}
      <Privacy />
    </div>
  );
}

/** Optional: a WhatsApp number so a mentor can send practice reminders. Off unless the student ticks the box. */
function Reminders() {
  const state = useFetch(() => api.contact(), []);
  return <Async state={state}>{(c) => <ReminderForm initial={c} />}</Async>;
}

function ReminderForm({ initial }) {
  const [phone, setPhone] = useState(initial.phone || '');
  const [opt, setOpt] = useState(initial.whatsappOptIn);
  const [msg, setMsg] = useState('');
  async function save(e) {
    e.preventDefault();
    try {
      const r = await api.saveContact(phone, opt);
      setPhone(r.phone || ''); setOpt(r.whatsappOptIn); setMsg('Saved.');
    } catch (err) { setMsg(err.message); }
  }
  return (
    <form className="card stack" onSubmit={save}>
      <h3>WhatsApp reminders (optional)</h3>
      <div>
        <label htmlFor="wa">WhatsApp number (with country code, or 10 digits for India)</label>
        <input id="wa" value={phone} onChange={(e) => setPhone(e.target.value)} inputMode="tel" placeholder="98765 43210" />
      </div>
      <label className="row" style={{ gap: 8 }}>
        <input type="checkbox" style={{ width: 'auto' }} checked={opt} onChange={(e) => setOpt(e.target.checked)} />
        <span className="small">My mentor may send me practice reminders on WhatsApp.</span>
      </label>
      {msg && <p className="small" role="status">{msg}</p>}
      <button className="btn">Save</button>
    </form>
  );
}

/** Download everything held about you. Students cannot delete accounts or history: the department keeps those records. */
function Privacy() {
  const [err, setErr] = useState('');
  async function download() {
    try {
      const data = await api.exportMyData();
      const url = URL.createObjectURL(new Blob([JSON.stringify(data, null, 2)], { type: 'application/json' }));
      const a = document.createElement('a');
      a.href = url; a.download = 'my-data.json'; a.click();
      URL.revokeObjectURL(url);
    } catch (e) { setErr(e.message); }
  }
  return (
    <div className="card stack">
      <h3>Your data</h3>
      <p className="small muted">See the <a href="/privacy" target="_blank" rel="noreferrer">privacy notice</a>.</p>
      <button className="btn ghost" type="button" onClick={download}>Download my data</button>
      {err && <p className="err" role="alert">{err}</p>}
    </div>
  );
}

/** A student's own score history and study time, so progress is visible to them too. */
function MyProgress() {
  const state = useFetch(() => api.myProgress(), []);
  return (
    <Async state={state}>
      {(p) => (
        <div className="card stack">
          <h3>Your progress</h3>
          <ScoreHistory attempts={p.attempts} />
          <MinutesChart days={p.days} />
        </div>
      )}
    </Async>
  );
}

/** The person's own usage numbers. */
function Usage() {
  const state = useFetch(() => api.myActivity(), []);
  return (
    <Async state={state}>
      {(a) => (
        <div className="card stack">
          <h3>Your activity</h3>
          <div className="row between"><span>Time spent in the app</span><b className="num">{fmtMinutes(a.minutesSpent)}</b></div>
          <div className="row between"><span>Last login</span><b>{fmtWhen(a.lastLoginAt)}</b></div>
          <div className="row between"><span>Number of logins</span><b className="num">{a.loginCount}</b></div>
          <p className="small muted">
            Time is counted only while the app is open on screen and you are using it. Your mentor and the head of
            department can see these numbers.
          </p>
        </div>
      )}
    </Async>
  );
}
