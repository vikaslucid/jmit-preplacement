import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import Markdown from '../components/Markdown.jsx';
import { Async, useFetch } from '../components/ui.jsx';
import { fmtWhen } from '../components/format.js';

const LANGS = { python: 'Python', c: 'C', cpp: 'C++', java: 'Java' };
const STARTER = {
  python: '# Read input with input(), print the answer with print()\n',
  c: '#include <stdio.h>\n\nint main() {\n    \n    return 0;\n}\n',
  cpp: '#include <iostream>\nusing namespace std;\n\nint main() {\n    \n    return 0;\n}\n',
  java: 'import java.util.*;\n\npublic class Main {\n    public static void main(String[] args) {\n        Scanner in = new Scanner(System.in);\n        \n    }\n}\n',
};
const VERDICT = { ACCEPTED: ['good', 'Accepted'], WRONG_ANSWER: ['bad', 'Wrong answer'], TIME_LIMIT: ['bad', 'Time limit exceeded'], RUNTIME_ERROR: ['bad', 'Runtime error'], COMPILE_ERROR: ['bad', 'Compile error'] };
const CASE = { OK: 'Passed', WRONG_ANSWER: 'Wrong answer', TIME_LIMIT: 'Too slow', RUNTIME_ERROR: 'Crashed' };

function load(key, fallback) { try { return localStorage.getItem(key) ?? fallback; } catch { return fallback; } }
function save(key, value) { try { localStorage.setItem(key, value); } catch { /* storage can be unavailable; the code stays on screen anyway */ } }

/** One problem: statement, a plain code editor, Run (samples only) and Submit (all tests, saved). */
export default function CodingProblem() {
  const { id } = useParams();
  const { user } = useAuth();
  const state = useFetch(() => api.codingProblem(id), [id]);
  const history = useFetch(() => (user.role === 'STUDENT' ? api.codingSubmissions(id) : Promise.resolve([])), [id]);
  return (
    <Async state={state}>
      {(p) => <Workspace key={id} p={p} student={user.role === 'STUDENT'} history={history} />}
    </Async>
  );
}

function Workspace({ p, student, history }) {
  const [lang, setLang] = useState(() => load(`code-lang-${p.id}`, 'python'));
  const [code, setCode] = useState(() => load(`code-${p.id}-${lang}`, STARTER[lang]));
  const [result, setResult] = useState(null);
  const [busy, setBusy] = useState('');
  const [error, setError] = useState('');

  useEffect(() => { save(`code-${p.id}-${lang}`, code); save(`code-lang-${p.id}`, lang); }, [code, lang, p.id]);

  function changeLang(next) {
    setLang(next);
    setCode(load(`code-${p.id}-${next}`, STARTER[next]));
    setResult(null);
  }

  async function go(kind) {
    setBusy(kind); setError(''); setResult(null);
    try {
      const r = kind === 'run' ? await api.runCode(p.id, lang, code) : await api.submitCode(p.id, lang, code);
      setResult({ ...r, kind });
      if (kind === 'submit') history.reload();
    } catch (e) { setError(e.message); } finally { setBusy(''); }
  }

  function onKey(e) {                       // Tab inserts spaces instead of leaving the editor
    if (e.key === 'Tab') {
      e.preventDefault();
      const t = e.target, s = t.selectionStart;
      const next = code.slice(0, s) + '    ' + code.slice(t.selectionEnd);
      setCode(next);
      requestAnimationFrame(() => { t.selectionStart = t.selectionEnd = s + 4; });
    }
  }

  return (
    <div className="stack">
      <Link to="/coding" className="small">&larr; All problems</Link>
      <div className="card stack">
        <div className="row between"><h2 style={{ margin: 0 }}>{p.title}</h2><span className="pill">{p.difficulty.toLowerCase()}</span></div>
        <Markdown text={p.statement} />
        {p.samples.map((s, i) => (
          <div className="row" style={{ gap: 10, flexWrap: 'wrap' }} key={i}>
            <div style={{ flex: 1, minWidth: 150 }}><div className="small muted">Sample input {i + 1}</div><pre className="code">{s.input}</pre></div>
            <div style={{ flex: 1, minWidth: 150 }}><div className="small muted">Sample output {i + 1}</div><pre className="code">{s.expected}</pre></div>
          </div>
        ))}
        <p className="small muted">Time limit {p.timeLimitSeconds} s per test.{lang === 'java' && ' In Java, name the class Main.'}</p>
      </div>

      <div className="card stack">
        <div className="row between">
          <label htmlFor="lang" className="small">Language</label>
          <select id="lang" value={lang} onChange={(e) => changeLang(e.target.value)}>
            {Object.entries(LANGS).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
          </select>
        </div>
        <textarea aria-label="Your code" value={code} onChange={(e) => setCode(e.target.value)} onKeyDown={onKey} spellCheck={false}
          autoCapitalize="off" autoCorrect="off" rows={16} maxLength={20000}
          style={{ fontFamily: 'ui-monospace, Menlo, Consolas, monospace', fontSize: 14, lineHeight: 1.45, whiteSpace: 'pre', overflow: 'auto', tabSize: 4 }} />
        <div className="row" style={{ gap: 8, flexWrap: 'wrap' }}>
          <button className="btn ghost" disabled={!!busy} onClick={() => go('run')}>{busy === 'run' ? 'Running...' : 'Run on samples'}</button>
          {student && <button className="btn" disabled={!!busy} onClick={() => go('submit')}>{busy === 'submit' ? 'Checking...' : 'Submit'}</button>}
        </div>
        {error && <p className="err" role="alert">{error}</p>}
        {result && <Outcome r={result} />}
      </div>

      {student && (
        <Async state={history}>
          {(rows) => rows.length > 0 && (
            <div className="card stack">
              <h3>Your submissions</h3>
              {rows.map((s) => (
                <div className="row between" key={s.id} style={{ gap: 8, flexWrap: 'wrap' }}>
                  <span><span className={`pill ${VERDICT[s.verdict][0]}`}>{VERDICT[s.verdict][1]}</span> <span className="small muted">{s.passed}/{s.total} tests · {LANGS[s.language]} · {fmtWhen(s.createdAt)}</span></span>
                  <button className="btn ghost small" onClick={() => { setLang(s.language); setCode(s.code); setResult(null); window.scrollTo(0, document.body.scrollHeight); }}>Load this code</button>
                </div>
              ))}
            </div>
          )}
        </Async>
      )}
    </div>
  );
}

function Outcome({ r }) {
  const [tone, label] = VERDICT[r.verdict];
  return (
    <div className="stack" role="status">
      <div><span className={`pill ${tone}`}>{r.kind === 'run' && r.verdict === 'ACCEPTED' ? 'Samples passed' : label}</span>{' '}
        {r.verdict !== 'COMPILE_ERROR' && <span className="small muted">{r.passed} of {r.total} tests passed{r.maxMs ? ` · slowest ${r.maxMs} ms` : ''}</span>}</div>
      {r.kind === 'run' && r.verdict === 'ACCEPTED' && <p className="small muted">Looks good. Press Submit to check it against the hidden tests.</p>}
      {r.compileError && <pre className="code">{r.compileError}</pre>}
      {r.cases.map((c) => (
        <div className="note" key={c.number}>
          <b>Test {c.number}{c.hidden ? ' (hidden)' : ''}:</b> {CASE[c.status]} <span className="small muted">{c.ms} ms</span>
          {!c.hidden && c.status !== 'OK' && (
            <div className="row" style={{ gap: 10, flexWrap: 'wrap', marginTop: 6 }}>
              <div style={{ flex: 1, minWidth: 140 }}><div className="small muted">Input</div><pre className="code">{c.input}</pre></div>
              <div style={{ flex: 1, minWidth: 140 }}><div className="small muted">Expected</div><pre className="code">{c.expected}</pre></div>
              <div style={{ flex: 1, minWidth: 140 }}><div className="small muted">Yours</div><pre className="code">{c.output}</pre></div>
            </div>
          )}
          {c.error && <pre className="code">{c.error}</pre>}
        </div>
      ))}
    </div>
  );
}
