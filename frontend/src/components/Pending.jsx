import { api } from '../api.js';
import { Async, useFetch } from './ui.jsx';
import { fmtWhen } from './format.js';

/**
 * Students who signed up and wait to be let in. Nobody outside JMIT can use the app because every self-made
 * account needs approval. A mentor sees the people who chose them; the HOD and Admin (dept) see everyone.
 */
export default function Pending({ dept = false, onChanged }) {
  const state = useFetch(() => api.pending(dept), [dept]);

  async function decide(s, approve) {
    if (!approve && !window.confirm(`Reject ${s.name}? The account is deleted.`)) return;
    try {
      await (approve ? api.approveSignup(s.id, dept) : api.rejectSignup(s.id, dept));
      state.reload();
      if (approve && onChanged) onChanged();
    } catch (e) { alert(e.message); }
  }

  return (
    <Async state={state}>
      {(list) => (list.length === 0 ? null : (
        <div className="card stack" role="region" aria-label="Signups waiting for approval">
          <h3>Waiting for approval ({list.length})</h3>
          <p className="small muted">These are older sign-up requests (students can no longer sign up themselves). They cannot log in until you approve them. Reject anyone you do not recognise.</p>
          <div className="scroll">
            <table>
              <thead><tr><th>Student</th><th>Batch</th><th>Chose mentor</th><th>Asked</th><th></th></tr></thead>
              <tbody>
                {list.map((s) => (
                  <tr key={s.id}>
                    <td>{s.name}<div className="small muted">{s.email}</div></td>
                    <td>{s.batch || <span className="muted">none</span>}</td>
                    <td>{s.mentorName || '-'}</td>
                    <td className="small">{fmtWhen(s.requestedAt)}</td>
                    <td>
                      <div className="row" style={{ gap: 6 }}>
                        <button className="btn small" onClick={() => decide(s, true)}>Approve</button>
                        <button className="btn ghost small" onClick={() => decide(s, false)}>Reject</button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      ))}
    </Async>
  );
}
