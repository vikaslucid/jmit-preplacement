import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../auth.jsx';

/** Log in. There is no sign-up: every account is created by a mentor, the HOD or the Admin. */
export default function Login() {
  const { login } = useAuth();
  const [role, setRole] = useState('STUDENT'); // which kind of account the person says they have
  const [form, setForm] = useState({ email: '', password: '' });
  const [error, setError] = useState('');
  const [fields, setFields] = useState({});
  const [busy, setBusy] = useState(false);

  const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }));

  async function submit(e) {
    e.preventDefault();
    setError('');
    setFields({});
    setBusy(true);
    try {
      await login(form.email, form.password, role);
      // After a login the router sees the new user and moves to the right home screen.
    } catch (err) {
      setError(err.message);
      setFields(err.fields || {});
      setBusy(false);
    }
  }

  const ROLES = [['STUDENT', 'Student'], ['FACULTY', 'Mentor'], ['HOD', 'Super Admin'], ['VIEWER', 'Dept Admin']];
  const roleName = ROLES.find(([k]) => k === role)[1];
  const note = {
    STUDENT: 'There is no sign-up. Your mentor creates your account and gives you a temporary password.',
    FACULTY: 'Mentor accounts are created by the Admin.',
    VIEWER: 'Department admin (HOD) accounts are set up by the super admin.',
    HOD: 'The super admin runs every department.',
  }[role];
  const FEATURES = [
    ['Practice quizzes', 'Technical topics for your department and non-technical skills, with instant results.'],
    ['Handout notes', 'Read or print a handout for every topic, with beginner to advanced level tests.'],
    ['Interview preparation', 'A STAR answer builder and the common questions to rehearse.'],
    ['Placement notices', 'Every drive, last date and apply link in one place, as soon as it is posted.'],
  ];
  return (
    <div className="login">
      <aside className="login-hero">
        <img src="logo.jpg" alt="JMIT logo" className="logo-big" width="84" height="84" />
        <h1>JMIT Pre-Placement Program</h1>
        <p className="lead">One place for JMIT students to prepare for placements, and for mentors to see how every student is progressing.</p>
        <ul className="feat">
          {FEATURES.map(([t, d], i) => (
            <li key={t}><span className="n">{i + 1}</span><div><b>{t}</b><span>{d}</span></div></li>
          ))}
        </ul>
        <p className="foot">JMIT · A closed system: accounts are created by your mentor.</p>
      </aside>
      <main className="login-main">
        <div className="auth">
          <h2 className="welcome">Welcome back</h2>
          <p className="muted" style={{ marginBottom: 16 }}>Choose how you log in.</p>
          <div className="rolepick" role="group" aria-label="I am a">
            {ROLES.map(([key, label]) => (
              <button key={key} type="button" aria-pressed={role === key}
                onClick={() => { setRole(key); setError(''); setFields({}); }}>
                {label}
              </button>
            ))}
          </div>
          <form className="card" onSubmit={submit} noValidate>
            <h2 style={{ fontSize: '1.2rem', marginBottom: 14 }}>{`Log in as ${roleName}`}</h2>
            <div className="field">
              <label htmlFor="email">Email</label>
              <input id="email" type="email" value={form.email} onChange={set('email')} autoComplete="email" required />
              {fields.email && <div className="err">{fields.email}</div>}
            </div>
            <div className="field">
              <label htmlFor="password">Password</label>
              <input id="password" type="password" value={form.password} onChange={set('password')}
                autoComplete="current-password" required />
              {fields.password && <div className="err">{fields.password}</div>}
            </div>
            {error && <p className="err" role="alert" style={{ marginBottom: 10 }}>{error}</p>}
            <p className="small muted" style={{ marginBottom: 10 }}>{note}</p>
            <div className="row between">
              <button className="btn" type="submit" disabled={busy}>{busy ? 'Please wait…' : 'Log in'}</button>
              <Link to="/forgot" className="small">Forgot your password?</Link>
            </div>
          </form>
        </div>
      </main>
    </div>
  );
}
