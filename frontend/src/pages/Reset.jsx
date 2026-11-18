import { useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { api } from '../api.js';

/** Step 2: the page the emailed link opens. */
export default function Reset() {
  const [params] = useSearchParams();
  const token = params.get('token') || '';
  const [pw, setPw] = useState('');
  const [done, setDone] = useState(false);
  const [error, setError] = useState('');

  async function submit(e) {
    e.preventDefault();
    setError('');
    try { await api.reset(token, pw); setDone(true); } catch (err) {
      setError(err.fields?.newPassword ? `New password ${err.fields.newPassword}` : err.message);
    }
  }

  return (
    <div className="auth">
      <h1>Choose a new password</h1>
      <form className="card stack" onSubmit={submit}>
        {done ? (
          <p>Your password is changed. <Link to="/login">Log in</Link></p>
        ) : (
          <>
            <div className="field">
              <label htmlFor="rp">New password (at least 8 characters)</label>
              <input id="rp" type="password" value={pw} onChange={(e) => setPw(e.target.value)} minLength={8} required autoComplete="new-password" />
            </div>
            {error && <p className="err" role="alert">{error}</p>}
            <button className="btn" disabled={!token}>Change password</button>
            {!token && <p className="err">This link is missing its token. Use the link from your email.</p>}
          </>
        )}
      </form>
    </div>
  );
}
