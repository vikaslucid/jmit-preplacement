import { useState } from 'react';
import { api } from '../api.js';

/**
 * Shown instead of the app on the first login with a temporary password (an account a mentor created, or after a
 * staff password reset). The person must choose their own password before they can continue.
 */
export default function ForcePassword({ onDone }) {
  const [form, setForm] = useState({ current: '', next: '', again: '' });
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  async function submit(e) {
    e.preventDefault();
    setError('');
    if (form.next !== form.again) { setError('The two new passwords do not match.'); return; }
    setBusy(true);
    try {
      await api.changePassword(form.current, form.next);
      await onDone();
    } catch (err) {
      setError(err.fields?.newPassword ? `New password ${err.fields.newPassword}` : err.message);
    } finally { setBusy(false); }
  }

  return (
    <form className="card stack" onSubmit={submit} style={{ maxWidth: 460, margin: '0 auto' }}>
      <h3>Choose your own password</h3>
      <p className="small muted">You signed in with a temporary password. Set a password only you know to continue.</p>
      <div><label htmlFor="fpCur">Temporary password</label>
        <input id="fpCur" type="password" autoComplete="current-password" value={form.current} onChange={set('current')} required /></div>
      <div><label htmlFor="fpNew">New password (at least 8 characters)</label>
        <input id="fpNew" type="password" autoComplete="new-password" value={form.next} onChange={set('next')} required minLength={8} /></div>
      <div><label htmlFor="fpAgain">Type the new password again</label>
        <input id="fpAgain" type="password" autoComplete="new-password" value={form.again} onChange={set('again')} required minLength={8} /></div>
      {error && <p className="err" role="alert">{error}</p>}
      <button className="btn" disabled={busy}>{busy ? 'Saving...' : 'Save and continue'}</button>
    </form>
  );
}
