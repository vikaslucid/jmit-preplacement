import { useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api.js';
import { Async, Percent, useFetch } from '../components/ui.jsx';

/** All topics, grouped by track. Each card has a quiz button and expandable handout notes. */
export default function Practice() {
  const state = useFetch(() => api.topics(), []);
  const [group, setGroup] = useState('TECHNICAL');
  return (
    <Async state={state}>
      {(topics) => {
        const groups = [
          ['TECHNICAL', 'Technical', topics.filter((t) => t.track === 'TECHNICAL' && !t.examPrep), ''],
          ['SOFT_SKILLS', 'Non-technical', topics.filter((t) => t.track === 'SOFT_SKILLS' && !t.examPrep), ''],
          ['EXAM', 'Exam preparation', topics.filter((t) => t.examPrep),
            'GATE, banking and government exams. These topics are not counted in your placement readiness.'],
        ].filter((g) => g[2].length > 0);
        const current = groups.find((g) => g[0] === group) || groups[0];
        return (
          <div className="stack">
            <div>
              <h2>Practice</h2>
              <p className="muted">Open a topic to read its handout and take quizzes. C Programming has three levels and chapter-wise practice.</p>
            </div>
            <div>
              <label htmlFor="pGroup">Show</label>
              <select id="pGroup" value={current ? current[0] : ''} onChange={(e) => setGroup(e.target.value)}>
                {groups.map((g) => <option key={g[0]} value={g[0]}>{g[1]} ({g[2].length})</option>)}
              </select>
            </div>
            {current && (
              <>
                {current[3] && <p className="muted small">{current[3]}</p>}
                <div className="grid g3">
                  {current[2].map((t) => <TopicCard key={t.id} t={t} />)}
                </div>
              </>
            )}
          </div>
        );
      }}
    </Async>
  );
}

function TopicCard({ t }) {
  const [notes, setNotes] = useState(null); // loaded the first time the handout is opened
  const [error, setError] = useState('');

  async function onToggle(e) {
    if (!e.target.open || notes) return;
    try {
      const detail = await api.topic(t.id);
      setNotes(detail.notes);
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <div className="card topic">
      <div>
        <span className="tag">{t.examPrep ? 'EXAM PREPARATION' : t.track === 'TECHNICAL' ? 'TECHNICAL' : 'NON-TECHNICAL'}</span>
        <h3>{t.name}</h3>
        <p className="muted small">{t.blurb}</p>
      </div>
      <div className="row between">
        <span className="small">{t.questionCount} questions &middot; Score: <Percent value={t.latestPercent} /></span>
        <Link className="btn small" to={`/topic/${t.id}`}>{t.latestPercent == null ? 'Open' : 'Continue'}</Link>
      </div>
      <details onToggle={onToggle}>
        <summary>Handout notes</summary>
        {error && <p className="err">{error}</p>}
        {!notes && !error && <p className="small muted">Loading…</p>}
        {notes && <ul>{notes.map((n) => <li key={n}>{n}</li>)}</ul>}
      </details>
    </div>
  );
}
