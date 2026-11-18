import { useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api.js';

/** Step 1 of "forgot password": ask for an email link. The answer is the same whether or not the email exists. */
export default function Forgot() {
  const [email, setEmail] = useState('');
  const [sent, setSent] = useState(false);
  const [error, setError] = useState('');

  async function submit(e) {
    e.preventDefault();
    setError('');
    try { await api.forgot(email); setSent(true); } catch (err) { setError(err.message); }
  }

  return (
    <div className="auth">
      <h1>Forgot password</h1>
      <form className="card stack" onSubmit={submit}>
        {sent ? (
          <p>If that email has an account and email is set up for this app, a reset link is on its way (valid for 30 minutes).
            If nothing arrives, ask your mentor or the programme admin to reset your password.</p>
        ) : (
          <>
            <div className="field">
              <label htmlFor="fe">Your email</label>
              <input id="fe" type="email" value={email} onChange={(e) => setEmail(e.target.value)} required />
            </div>
            {error && <p className="err" role="alert">{error}</p>}
            <button className="btn">Send reset link</button>
          </>
        )}
        <Link to="/login" className="small">Back to login</Link>
      </form>
    </div>
  );
}
