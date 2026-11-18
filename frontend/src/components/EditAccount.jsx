import { useState } from 'react';

/**
 * A small form to change someone's name and email (and batch, for a student).
 * It does not know which endpoint to call: the page passes onSave, so the same form serves the HOD, the Admin and mentors.
 */
export default function EditAccount({ person, onSave, onSaved, onClose }) {
  const [form, setForm] = useState({ name: person.name || '', email: person.email || '', batch: person.batch || '' });
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  async function submit(e) {
    e.preventDefault();
    setError(''); setBusy(true);
    try {
      await onSave({ name: form.name, email: form.email, batch: person.isStudent ? form.batch : null });
      onSaved();
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <form className="card stack" onSubmit={submit}>
      <h3>Edit {person.name}</h3>
      <div>
        <label htmlFor="eaName">Name</label>
        <input id="eaName" value={form.name} onChange={set('name')} required maxLength={100} />
      </div>
      <div>
        <label htmlFor="eaEmail">Email</label>
        <input id="eaEmail" type="email" value={form.email} onChange={set('email')} required maxLength={190} />
        <p className="small muted">They log in with this email. Changing it takes effect at once.</p>
      </div>
      {person.isStudent && (
        <div>
          <label htmlFor="eaBatch">Batch</label>
          <input id="eaBatch" value={form.batch} onChange={set('batch')} maxLength={40} />
        </div>
      )}
      {error && <p className="err" role="alert">{error}</p>}
      <div className="row">
        <button className="btn" disabled={busy}>{busy ? 'Saving...' : 'Save changes'}</button>
        <button type="button" className="btn light" onClick={onClose}>Cancel</button>
      </div>
    </form>
  );
}
