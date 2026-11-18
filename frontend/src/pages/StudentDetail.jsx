import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import { Async, useFetch } from '../components/ui.jsx';
import { MinutesChart, ScoreHistory } from '../components/Charts.jsx';
import { fmtMinutes, fmtWhen } from '../components/format.js';

/**
 * One student as a mentor (own mentees) or the admin (everyone) sees them: activity, score history,
 * and the mentor's private notes with follow-up dates. Students never see this page or the notes.
 */
export default function StudentDetail() {
  const { id } = useParams();
  const { user } = useAuth();
  const admin = user.role === 'HOD' || user.role === 'VIEWER';
  const readOnly = false;
  const state = useFetch(() => api.studentDetail(id, admin), [id, admin]);
  return (
    <Async state={state}>
      {(s) => (
        <div className="stack">
          <p><Link to={admin ? '/hod' : '/cohort'}>&larr; Back to the list</Link></p>
          <div>
            <h2>{s.name}</h2>
            <p className="muted small">{s.email}{s.batch ? ` · ${s.batch}` : ''}{s.mentorName ? ` · Mentor: ${s.mentorName}` : ' · No mentor'}</p>
          </div>

          <div className="grid g3">
            <div className="card"><span className="eyebrow">Last active</span><div><b>{fmtWhen(s.lastActiveAt)}</b></div>
              <div className="small muted">{s.inactiveDays == null ? 'Has not logged in yet' : s.inactiveDays === 0 ? 'Today' : `${s.inactiveDays} day${s.inactiveDays === 1 ? '' : 's'} ago`}</div></div>
            <div className="card"><span className="eyebrow">Time in app</span><div><b>{fmtMinutes(s.minutesSpent)}</b></div></div>
            <div className="card"><span className="eyebrow">Logins</span><div><b>{s.loginCount}</b></div></div>
          </div>

          <div className="card stack"><h3>Time in the app</h3><MinutesChart days={s.progress.days} /></div>
          <div className="card stack"><h3>Quiz scores over time</h3>
            <ScoreHistory attempts={s.progress.attempts} />
            <RecentAttempts attempts={s.progress.attempts} />
          </div>
          <Notes student={s} admin={admin} readOnly={readOnly} onChanged={state.reload} />
        </div>
      )}
    </Async>
  );
}

function RecentAttempts({ attempts }) {
  const recent = [...attempts].reverse().slice(0, 8);
  if (recent.length === 0) return null;
  return (
    <div className="scroll">
      <table>
        <thead><tr><th>When</th><th>Topic</th><th>Kind</th><th>Score</th></tr></thead>
        <tbody>
          {recent.map((a, i) => (
            <tr key={i}>
              <td className="small">{fmtWhen(a.takenAt)}</td>
              <td>{a.topic}</td>
              <td className="small">{a.scored ? (a.level ? a.level.toLowerCase() : 'whole topic') : `practice: ${a.section}`}</td>
              <td className="num">{a.score}/{a.total} ({a.percent}%)</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

function Notes({ student, admin, readOnly, onChanged }) {
  const [text, setText] = useState('');
  const [date, setDate] = useState('');
  const [error, setError] = useState('');
  const today = new Date().toISOString().slice(0, 10);

  async function add(e) {
    e.preventDefault();
    setError('');
    try {
      await api.addNote(student.id, admin, text, date);
      setText(''); setDate(''); onChanged();
    } catch (err) { setError(err.message); }
  }
  async function toggle(n) {
    try { await api.noteDone(n.id, !n.done); onChanged(); } catch (err) { setError(err.message); }
  }

  return (
    <div className="card stack">
      <h3>Mentor notes</h3>
      <p className="small muted">Not shown to the student in the app. Only the mentor and the admin can see them. If a student asks for a copy of their data, these notes are included, so write them factually and respectfully.</p>
      {!readOnly && <form className="stack" onSubmit={add}>
        <label htmlFor="nt">New note</label>
        <textarea id="nt" rows="3" maxLength="1000" value={text} onChange={(e) => setText(e.target.value)} required />
        <label htmlFor="nd">Follow up on (optional)</label>
        <input id="nd" type="date" min={today} value={date} onChange={(e) => setDate(e.target.value)} />
        {error && <p className="err" role="alert">{error}</p>}
        <div><button className="btn">Add note</button></div>
      </form>}
      {student.notes.length === 0 && <p className="small muted">No notes yet.</p>}
      {student.notes.map((n) => (
        <div key={n.id} className="stack" style={{ borderTop: '1px solid var(--surface2)', paddingTop: 8 }}>
          <span style={n.done ? { textDecoration: 'line-through', opacity: 0.6 } : undefined}>{n.text}</span>
          <div className="row small muted" style={{ gap: 10, flexWrap: 'wrap' }}>
            <span>{n.authorName}, {fmtWhen(n.createdAt)}</span>
            {n.followUpOn && <span className="pill plain">Follow up {n.followUpOn}</span>}
            {n.followUpOn && (n.mine || admin) && (
              <button className="btn ghost small" onClick={() => toggle(n)}>{n.done ? 'Reopen' : 'Mark done'}</button>
            )}
          </div>
        </div>
      ))}
    </div>
  );
}
