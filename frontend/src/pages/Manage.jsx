import { useEffect, useState } from 'react';
import { api } from '../api.js';
import { Async, useFetch } from '../components/ui.jsx';

const LEVELS = ['BEGINNER', 'INTERMEDIATE', 'ADVANCED'];
const LABEL = { BEGINNER: 'Beginner', INTERMEDIATE: 'Intermediate', ADVANCED: 'Advanced' };

const emptyForm = () => ({
  level: 'BEGINNER', section: '', text: '', code: '', options: ['', '', '', ''], correctIndex: 0, explanation: '',
});

/**
 * Faculty screen to add, edit and remove quiz questions. Everything is checked again on the server,
 * so this page only needs to be convenient, not trusted.
 */
export default function Manage() {
  const topics = useFetch(() => api.topics(), []);
  return <Async state={topics}>{(list) => <Editor topics={list} />}</Async>;
}

function Editor({ topics }) {
  const [topicId, setTopicId] = useState(topics[0]?.id);
  const [section, setSection] = useState('');
  const [level, setLevel] = useState('');
  const [form, setForm] = useState(null);      // null = hidden; otherwise the question being added/edited
  const [editingId, setEditingId] = useState(null);
  const [view, setView] = useState('all');     // all | unreviewed | hard

  const detail = useFetch(() => api.topic(topicId), [topicId]);
  const list = useFetch(() => api.manageList(topicId, { section, level }), [topicId, section, level]);
  useEffect(() => { setSection(''); setLevel(''); setForm(null); }, [topicId]);

  const sections = detail.data?.sections?.map((s) => s.name) ?? [];
  const hasLevels = (detail.data?.levels?.length ?? 0) > 0;

  function startAdd() {
    setEditingId(null);
    setForm({ ...emptyForm(), section: section || sections[0] || '', level: level || 'BEGINNER' });
  }
  function startEdit(q) {
    setEditingId(q.id);
    setForm({
      level: q.level || 'BEGINNER', section: q.section || '', text: q.text, code: q.code || '',
      options: [...q.options], correctIndex: q.correctIndex, explanation: q.explanation || '',
    });
  }
  async function toggleReviewed(q) {
    try { await api.reviewQuestion(q.id, !q.reviewedAt); list.reload(); } catch (e) { alert(e.message); }
  }
  async function remove(q) {
    if (!window.confirm('Remove this question? Students will no longer see it.')) return;
    try { await api.manageRemove(q.id); list.reload(); detail.reload(); } catch (e) { alert(e.message); }
  }
  function saved() { setForm(null); setEditingId(null); list.reload(); detail.reload(); }

  return (
    <div className="stack">
      <div>
        <h2>Manage questions and handouts</h2>
        <p className="muted small">Changes show to students immediately. Removed questions are hidden, not deleted.</p>
      </div>

      <div className="card row">
        <div>
          <label htmlFor="mt">Topic</label>
          <select id="mt" value={topicId} onChange={(e) => setTopicId(Number(e.target.value))}>
            {topics.map((t) => <option key={t.id} value={t.id}>{t.name}</option>)}
          </select>
        </div>
        {sections.length > 0 && (
          <div>
            <label htmlFor="ms">Section</label>
            <select id="ms" value={section} onChange={(e) => setSection(e.target.value)}>
              <option value="">All</option>
              {sections.map((s) => <option key={s}>{s}</option>)}
            </select>
          </div>
        )}
        {hasLevels && (
          <div>
            <label htmlFor="ml">Level</label>
            <select id="ml" value={level} onChange={(e) => setLevel(e.target.value)}>
              <option value="">All</option>
              {LEVELS.map((l) => <option key={l} value={l}>{LABEL[l]}</option>)}
            </select>
          </div>
        )}
        <div>
          <label htmlFor="mv">Show</label>
          <select id="mv" value={view} onChange={(e) => setView(e.target.value)}>
            <option value="all">All questions</option>
            <option value="reported">Reported by students</option>
            <option value="unreviewed">Not yet reviewed</option>
            <option value="hard">Students find hard (under 40% right)</option>
            <option value="wrong">Possibly wrong (under 20% right)</option>
          </select>
        </div>
        <button className="btn" onClick={startAdd}>Add question</button>
      </div>

      {form && (
        <QuestionForm key={editingId ?? 'new'} topicId={topicId} editingId={editingId} initial={form}
          hasLevels={hasLevels} sections={sections} onSaved={saved} onCancel={() => setForm(null)} />
      )}

      {detail.data && <HandoutEditor key={topicId} topicId={topicId} initial={detail.data.handout || ''} onSaved={detail.reload} />}

      <Async state={list}>
        {(all) => {
          const qs = all.filter((q) => view === 'all'
            || (view === 'reported' && q.reports > 0)
            || (view === 'unreviewed' && !q.reviewedAt)
            || (view === 'hard' && q.timesAnswered >= 10 && q.timesCorrect / q.timesAnswered < 0.4)
            || (view === 'wrong' && q.timesAnswered >= 10 && q.timesCorrect / q.timesAnswered < 0.2));
          const reviewed = all.filter((q) => q.reviewedAt).length;
          return (
          <div className="stack">
            <p className="small muted">
              {qs.length} question{qs.length === 1 ? '' : 's'} shown. {reviewed} of {all.length} reviewed by a teacher.
            </p>
            {qs.map((q) => (
              <div className="card stack" key={q.id}>
                <div className="small muted">
                  {q.level ? LABEL[q.level] : 'No level'}{q.section ? ` · ${q.section}` : ''}
                </div>
                <b>{q.text}</b>
                {q.code && <pre className="code">{q.code}</pre>}
                <ol type="A" className="small" style={{ margin: 0 }}>
                  {q.options.map((o, i) => (
                    <li key={i} style={i === q.correctIndex ? { fontWeight: 700 } : undefined}>
                      {o}{i === q.correctIndex ? '  ✓' : ''}
                    </li>
                  ))}
                </ol>
                {q.explanation && <span className="small muted">{q.explanation}</span>}
                <Accuracy q={q} />
                <div className="row">
                  <button className="btn ghost small" onClick={() => toggleReviewed(q)}>
                    {q.reviewedAt ? 'Clear reviewed mark' : 'Mark as reviewed'}
                  </button>
                  <button className="btn ghost small" onClick={() => startEdit(q)}>Edit</button>
                  <button className="btn ghost small" onClick={() => remove(q)}>Remove</button>
                </div>
              </div>
            ))}
          </div>
          );
        }}
      </Async>
    </div>
  );
}

/** How students are doing on this question, and whether a teacher has checked it. */
function Accuracy({ q }) {
  const n = q.timesAnswered;
  const pct = n ? Math.round((100 * q.timesCorrect) / n) : null;
  const flag = n >= 10 && pct < 20 ? ['bad', 'Check the answer key'] : n >= 10 && pct < 40 ? ['warn', 'Hard']
    : n >= 10 && pct > 95 ? ['plain', 'Very easy'] : null;
  return (
    <div className="row small" style={{ gap: 8, flexWrap: 'wrap' }}>
      <span className="muted">{n ? `${pct}% right, answered ${n} time${n === 1 ? '' : 's'}` : 'Not answered yet'}</span>
      {flag && <span className={`pill ${flag[0]}`}>{flag[1]}</span>}
      {q.reviewedAt
        ? <span className="pill good">Reviewed by {q.reviewedBy}</span>
        : <span className="pill plain">Not reviewed</span>}
      {q.reports > 0 && <span className="pill bad" style={{ marginLeft: 6 }}>{q.reports} student report{q.reports > 1 ? 's' : ''}</span>}
    </div>
  );
}

function QuestionForm({ topicId, editingId, initial, hasLevels, sections, onSaved, onCancel }) {
  const [f, setF] = useState(initial);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const set = (patch) => setF((x) => ({ ...x, ...patch }));
  const setOption = (i, v) => set({ options: f.options.map((o, idx) => (idx === i ? v : o)) });

  async function save(e) {
    e.preventDefault();
    setBusy(true);
    setError('');
    const options = f.options.map((o) => o.trim()).filter(Boolean);
    // keep the correct answer pointing at the same text after empty options are dropped
    const correctText = f.options[f.correctIndex]?.trim();
    const correctIndex = options.indexOf(correctText);
    if (correctIndex < 0) {
      setError('Pick a correct answer that has text.');
      setBusy(false);
      return;
    }
    const body = {
      topicId, level: hasLevels ? f.level : null, section: f.section.trim() || null, text: f.text,
      code: f.code || null, options, correctIndex, explanation: f.explanation || null,
    };
    try {
      if (editingId) await api.manageUpdate(editingId, body);
      else await api.manageCreate(body);
      onSaved();
    } catch (err) {
      const fields = Object.values(err.fields || {}).join(' ');
      setError(`${err.message}${fields ? ' ' + fields : ''}`);
    } finally {
      setBusy(false);
    }
  }

  return (
    <form className="card stack" onSubmit={save}>
      <h3>{editingId ? 'Edit question' : 'New question'}</h3>
      {hasLevels && (
        <div className="row">
          <div>
            <label htmlFor="fl">Level</label>
            <select id="fl" value={f.level} onChange={(e) => set({ level: e.target.value })}>
              {LEVELS.map((l) => <option key={l} value={l}>{LABEL[l]}</option>)}
            </select>
          </div>
          <div style={{ flex: 1 }}>
            <label htmlFor="fs">Section</label>
            <input id="fs" type="text" list="sections" value={f.section} onChange={(e) => set({ section: e.target.value })} />
            <datalist id="sections">{sections.map((s) => <option key={s} value={s} />)}</datalist>
          </div>
        </div>
      )}
      <div>
        <label htmlFor="ft">Question</label>
        <textarea id="ft" required maxLength={1000} value={f.text} onChange={(e) => set({ text: e.target.value })} />
      </div>
      <div>
        <label htmlFor="fc">Code (optional)</label>
        <textarea id="fc" maxLength={2000} className="mono" value={f.code} onChange={(e) => set({ code: e.target.value })} />
      </div>
      <fieldset style={{ border: 0, padding: 0, margin: 0 }}>
        <legend style={{ fontWeight: 600, marginBottom: 4 }}>Options (tick the correct one; leave extra ones empty)</legend>
        {f.options.map((o, i) => (
          <div className="row" key={i} style={{ marginBottom: 6, flexWrap: 'nowrap' }}>
            <input type="radio" name="correct" aria-label={`Option ${i + 1} is correct`}
              checked={f.correctIndex === i} onChange={() => set({ correctIndex: i })} />
            <input type="text" aria-label={`Option ${i + 1}`} value={o} maxLength={500}
              onChange={(e) => setOption(i, e.target.value)} />
          </div>
        ))}
      </fieldset>
      <div>
        <label htmlFor="fe">Explanation (shown after the quiz)</label>
        <textarea id="fe" maxLength={1000} value={f.explanation} onChange={(e) => set({ explanation: e.target.value })} />
      </div>
      {error && <p className="err" role="alert">{error}</p>}
      <div className="row">
        <button className="btn" disabled={busy}>{busy ? 'Saving…' : 'Save'}</button>
        <button type="button" className="btn ghost" onClick={onCancel}>Cancel</button>
      </div>
    </form>
  );
}

/** Teachers edit the topic's handout here. Simple markdown: ## heading, - list, ``` code ```, **bold**. */
function HandoutEditor({ topicId, initial, onSaved }) {
  const [open, setOpen] = useState(false);
  const [text, setText] = useState(initial);
  const [msg, setMsg] = useState('');
  async function save() {
    setMsg('');
    try { await api.saveHandout(topicId, text); setMsg('Saved.'); onSaved(); } catch (e) { setMsg(e.message); }
  }
  return (
    <details className="card" open={open} onToggle={(e) => setOpen(e.currentTarget.open)}>
      <summary><b>Edit this topic's handout</b></summary>
      <p className="small muted">Use ## for a heading, - for a list item, ``` for code and **bold**. Students see the result on the topic page.</p>
      <textarea rows="16" value={text} onChange={(e) => setText(e.target.value)} maxLength={30000}
        style={{ width: '100%', fontFamily: 'monospace' }} aria-label="Handout text" />
      <div className="row" style={{ marginTop: 8 }}>
        <button className="btn small" type="button" onClick={save}>Save handout</button>
        {msg && <span className="small" role="status">{msg}</span>}
      </div>
    </details>
  );
}
