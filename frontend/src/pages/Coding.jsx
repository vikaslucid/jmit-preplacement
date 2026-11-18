import { useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import { Async, useFetch } from '../components/ui.jsx';

const LEVEL_TONE = { EASY: 'good', MEDIUM: 'warn', HARD: 'bad' };

/** The list of coding problems. Students see their solved ticks; staff also get the add-problem form. */
export default function Coding() {
  const { user } = useAuth();
  const staff = user.role !== 'STUDENT';
  const canAdd = staff;                     // mentors, Department Admins and the Super Admin
  const state = useFetch(() => api.codingProblems(), []);
  const [filter, setFilter] = useState('ALL');
  const [tag, setTag] = useState('');
  const [q, setQ] = useState('');

  async function toggle(p) {
    try { await api.setCodingActive(p.id, !p.active); state.reload(); } catch (e) { alert(e.message); }
  }
  async function remove(p) {
    if (!window.confirm(`Delete "${p.title}" and every student's submissions for it?`)) return;
    try { await api.deleteCodingProblem(p.id); state.reload(); } catch (e) { alert(e.message); }
  }

  return (
    <div className="stack">
      <h2>Coding practice</h2>
      <Async state={state}>
        {(list) => {
          const solved = list.filter((p) => p.solved).length;
          const tags = [...new Set(list.map((p) => p.tag).filter(Boolean))].sort();
          const shown = list.filter((p) => (filter === 'ALL' || p.difficulty === filter) && (!tag || p.tag === tag)
            && (!q || p.title.toLowerCase().includes(q.toLowerCase())));
          return (
            <>
              {!staff && <p className="muted">Solved <b>{solved}</b> of {list.length}. Write a program, run it on the samples, then submit it to be checked against hidden tests.</p>}
              <div className="row" style={{ gap: 8, flexWrap: 'wrap' }}>
                {['ALL', 'EASY', 'MEDIUM', 'HARD'].map((l) => (
                  <button key={l} className={`btn small ${filter === l ? '' : 'ghost'}`} onClick={() => setFilter(l)}>{l === 'ALL' ? 'All' : l[0] + l.slice(1).toLowerCase()}</button>
                ))}
                <select aria-label="Topic" value={tag} onChange={(e) => setTag(e.target.value)}>
                  <option value="">All topics</option>
                  {tags.map((t) => <option key={t} value={t}>{t}</option>)}
                </select>
                <input aria-label="Search problems" placeholder="Search" value={q} onChange={(e) => setQ(e.target.value)} style={{ maxWidth: 180 }} />
              </div>
              <div className="card">
                {shown.length === 0 && <p className="muted small">No problems here yet.</p>}
                {shown.map((p) => (
                  <div className="row between" key={p.id} style={{ padding: '10px 0', borderBottom: '1px solid var(--line)', gap: 8, flexWrap: 'wrap' }}>
                    <Link to={`/coding/${p.id}`} style={{ flex: 1, minWidth: 200 }}>
                      <b>{p.solved ? '✓ ' : ''}{p.title}</b>
                      <div className="small muted">{[p.tag, p.department || 'All departments'].filter(Boolean).join(' · ')}{!p.active && ' · hidden from students'}</div>
                    </Link>
                    <span className={`pill ${LEVEL_TONE[p.difficulty]}`}>{p.difficulty.toLowerCase()}</span>
                    {!staff && <span className="small muted">{p.solved ? 'Solved' : p.tried ? 'Tried' : ''}</span>}
                    {staff && (
                      <span className="row" style={{ gap: 6 }}>
                        <button className="btn ghost small" onClick={() => toggle(p)}>{p.active ? 'Hide' : 'Show'}</button>
                        <button className="btn ghost small" onClick={() => remove(p)}>Delete</button>
                      </span>
                    )}
                  </div>
                ))}
              </div>
            </>
          );
        }}
      </Async>
      {canAdd && <AddProblem user={user} onAdded={state.reload} />}
    </div>
  );
}

function AddProblem({ user, onAdded }) {
  const empty = { title: '', statement: '', difficulty: 'EASY', tag: '', departmentId: '' };
  const [f, setF] = useState(empty);
  const [tests, setTests] = useState([{ input: '', expected: '', hidden: false }, { input: '', expected: '', hidden: true }]);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const depts = useFetch(() => (user.role === 'HOD' ? api.departments() : Promise.resolve([])), []);
  const set = (k) => (e) => setF({ ...f, [k]: e.target.value });
  const setTest = (i, k, v) => setTests(tests.map((t, j) => (j === i ? { ...t, [k]: v } : t)));

  async function submit(e) {
    e.preventDefault();
    setError(''); setBusy(true);
    try {
      await api.createCodingProblem({ ...f, departmentId: f.departmentId || null, tests });
      setF(empty);
      setTests([{ input: '', expected: '', hidden: false }, { input: '', expected: '', hidden: true }]);
      onAdded();
    } catch (err) { setError(err.fields ? Object.values(err.fields).join(', ') : err.message); } finally { setBusy(false); }
  }

  return (
    <details className="card">
      <summary><b>Add a problem</b></summary>
      <form className="stack" onSubmit={submit} style={{ marginTop: 12 }}>
        <div><label htmlFor="cpT">Title</label><input id="cpT" value={f.title} onChange={set('title')} required maxLength={150} /></div>
        <div><label htmlFor="cpS">Statement (say clearly what the input and output are)</label>
          <textarea id="cpS" rows={6} value={f.statement} onChange={set('statement')} required maxLength={8000} /></div>
        <div className="row" style={{ gap: 10, flexWrap: 'wrap' }}>
          <div><label htmlFor="cpD">Level</label>
            <select id="cpD" value={f.difficulty} onChange={set('difficulty')}><option>EASY</option><option>MEDIUM</option><option>HARD</option></select></div>
          <div><label htmlFor="cpG">Topic label</label><input id="cpG" value={f.tag} onChange={set('tag')} maxLength={60} /></div>
          {user.role === 'HOD' && (
            <div><label htmlFor="cpP">For</label>
              <select id="cpP" value={f.departmentId} onChange={set('departmentId')}>
                <option value="">All departments</option>
                {(depts.data || []).map((d) => <option key={d.id} value={d.id}>{d.code}</option>)}
              </select></div>
          )}
        </div>
        <h4 style={{ margin: 0 }}>Test cases</h4>
        <p className="small muted">The first case(s) marked "Show to students" are the samples. Hidden cases decide the verdict but students never see them. Output is compared ignoring spaces at line ends.</p>
        {tests.map((t, i) => (
          <div className="note stack" key={i}>
            <div className="row" style={{ gap: 10, flexWrap: 'wrap' }}>
              <div style={{ flex: 1, minWidth: 160 }}><label>Input</label>
                <textarea rows={3} value={t.input} onChange={(e) => setTest(i, 'input', e.target.value)} style={{ fontFamily: 'monospace' }} required /></div>
              <div style={{ flex: 1, minWidth: 160 }}><label>Expected output</label>
                <textarea rows={3} value={t.expected} onChange={(e) => setTest(i, 'expected', e.target.value)} style={{ fontFamily: 'monospace' }} required /></div>
            </div>
            <div className="row between">
              <label className="small"><input type="checkbox" checked={!t.hidden} onChange={(e) => setTest(i, 'hidden', !e.target.checked)} /> Show to students (sample)</label>
              {tests.length > 2 && <button type="button" className="btn ghost small" onClick={() => setTests(tests.filter((_, j) => j !== i))}>Remove</button>}
            </div>
          </div>
        ))}
        <button type="button" className="btn ghost small" onClick={() => setTests([...tests, { input: '', expected: '', hidden: true }])}>+ Add test case</button>
        {error && <p className="err" role="alert">{error}</p>}
        <button className="btn" disabled={busy}>{busy ? 'Saving...' : 'Save problem'}</button>
      </form>
    </details>
  );
}
