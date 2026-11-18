import { useEffect, useRef, useState } from 'react';
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { api } from '../api.js';
import { Async, Bar, useFetch } from '../components/ui.jsx';

/**
 * One quiz. Answers are collected in the browser and graded by the server when the student finishes,
 * so the answer key never reaches the browser before submitting.
 */
export default function Quiz() {
  const { topicId } = useParams();
  const [params] = useSearchParams();
  const level = params.get('level') || undefined;
  const section = params.get('section') || undefined;
  const [round, setRound] = useState(0); // bump to fetch a fresh random set for "Retake"
  const state = useFetch(() => api.quiz(topicId, { level, section }), [topicId, level, section, round]);
  return (
    <Async state={state}>
      {(quiz) => (
        <QuizRunner key={`${topicId}-${level}-${section}-${round}`} quiz={quiz} level={level} section={section}
          onRetake={() => setRound((r) => r + 1)} />
      )}
    </Async>
  );
}

/** Timed mock test: the server starts the clock; the browser shows a countdown and submits when it reaches zero. */
export function MockQuiz() {
  const { topicId } = useParams();
  const [params] = useSearchParams();
  const level = params.get('level') || undefined;
  const [round, setRound] = useState(0);
  const state = useFetch(() => api.startMock(topicId, level), [topicId, level, round]);
  return (
    <Async state={state}>
      {(m) => (
        <QuizRunner key={`${m.sessionId}`} quiz={m.quiz} level={level} mock={{ sessionId: m.sessionId, limitSec: m.limitSeconds }}
          onRetake={() => setRound((r) => r + 1)} />
      )}
    </Async>
  );
}

function Clock({ limitSec, onZero }) {
  const [left, setLeft] = useState(limitSec);
  const zero = useRef(onZero);
  zero.current = onZero;                            // always the latest answers, not the ones from the first render
  useEffect(() => {
    const end = Date.now() + limitSec * 1000;      // wall-clock based, so a sleeping tab cannot slow it down
    const id = setInterval(() => {
      const s = Math.max(0, Math.round((end - Date.now()) / 1000));
      setLeft(s);
      if (s === 0) { clearInterval(id); zero.current(); }
    }, 500);
    return () => clearInterval(id);
  }, []); // eslint-disable-line react-hooks/exhaustive-deps
  const m = Math.floor(left / 60), s = String(left % 60).padStart(2, '0');
  return <span className={`pill ${left <= 60 ? 'bad' : 'good'}`} role="timer" aria-live="off">{m}:{s} left</span>;
}

const LEVEL_LABEL = { BEGINNER: 'Beginner', INTERMEDIATE: 'Intermediate', ADVANCED: 'Advanced' };

/** "Pointers · Advanced", "Intermediate level test", or just the topic name. */
function quizLabel(quiz, level, section) {
  const parts = [];
  if (section) parts.push(section);
  if (level) parts.push(LEVEL_LABEL[level] + (section ? '' : ' level test'));
  return parts.length ? `${quiz.topicName} \u00b7 ${parts.join(' \u00b7 ')}` : quiz.topicName;
}

function QuizRunner({ quiz, level, section, onRetake, mock }) {
  const navigate = useNavigate();
  const [i, setI] = useState(0);
  const [picks, setPicks] = useState({}); // questionId -> chosen option index
  const [result, setResult] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  const total = quiz.questions.length;
  const q = quiz.questions[i];
  const unanswered = total - Object.keys(picks).length;

  useEffect(() => { window.scrollTo(0, 0); }, [i, result]);

  async function finish() {
    setBusy(true);
    setError('');
    try {
      const answers = Object.entries(picks).map(([questionId, selectedIndex]) => ({
        questionId: Number(questionId), selectedIndex,
      }));
      setResult(mock ? await api.submitMock(mock.sessionId, answers) : await api.submit(quiz.topicId, answers, { level, section }));
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  if (result) return <Result result={result} topicId={quiz.topicId} onRetake={onRetake} />;

  if (total === 0) return <div className="card"><p>This topic has no questions yet.</p></div>;

  return (
    <div className="card stack">
      <div className="row between">
        <span className="eyebrow">{mock ? 'Timed mock · ' : ''}{quizLabel(quiz, level, section)} &middot; Question {i + 1} of {total}</span>
        {mock && <Clock limitSec={mock.limitSec} onZero={finish} />}
        <button className="btn ghost small" onClick={() => navigate(`/topic/${quiz.topicId}`)}>Exit</button>
      </div>
      <Bar percent={Math.round((100 * i) / total)} />
      {!quiz.scored && <p className="small muted">Practice only: this does not change your score.</p>}
      <h3 style={{ fontFamily: 'var(--body)', fontWeight: 600 }}>{q.text}</h3>
      {q.code && <pre className="code" tabIndex={0}>{q.code}</pre>}
      <div role="group" aria-label="Answer options">
        {q.options.map((o, idx) => (
          <button key={idx} className={`opt ${picks[q.id] === idx ? 'picked' : ''}`}
            aria-pressed={picks[q.id] === idx}
            onClick={() => setPicks((p) => ({ ...p, [q.id]: idx }))}>
            {o}
          </button>
        ))}
      </div>
      {error && <p className="err" role="alert">{error}</p>}
      <div className="row between">
        <button className="btn ghost" disabled={i === 0} onClick={() => setI(i - 1)}>Back</button>
        {i < total - 1 ? (
          <button className="btn" onClick={() => setI(i + 1)}>Next</button>
        ) : (
          <button className="btn" disabled={busy} onClick={finish}>{busy ? 'Marking…' : 'Finish quiz'}</button>
        )}
      </div>
      {i === total - 1 && unanswered > 0 && (
        <p className="small muted">{unanswered} question{unanswered > 1 ? 's' : ''} unanswered. They will count as wrong.</p>
      )}
    </div>
  );
}

/** Lets a student flag a question that looks wrong; teachers see the count in the Questions tab. */
function ReportButton({ id }) {
  const [state, setState] = useState('idle');
  async function send() {
    setState('busy');
    try { await api.reportQuestion(id); setState('done'); } catch { setState('error'); }
  }
  if (state === 'done') return <div className="small muted">Thanks, your teacher will check this question.</div>;
  return (
    <div className="small">
      <button type="button" className="linklike" onClick={send} disabled={state === 'busy'}>Report a problem with this question</button>
      {state === 'error' && <span className="err"> Could not send. Try again.</span>}
    </div>
  );
}

function Result({ result, topicId, onRetake }) {
  const message = result.percent >= 75
    ? 'Strong result. Try another topic.'
    : result.percent >= 50
      ? 'Good start. Read the handout and retake to improve.'
      : 'Read the handout, then try again. Early scores are expected.';
  return (
    <div className="card stack">
      <span className="eyebrow">{result.topicName}</span>
      <h2>You scored {result.score} out of {result.total}</h2>
      <p>{message}</p>
      <p className="small muted">
        {result.scored ? 'This result is now part of your topic score.' : 'Practice only: your topic score is unchanged.'}
      </p>
      {result.review.map((r, idx) => (
        <div className="note" key={r.questionId}>
          <b>{idx + 1}. {r.text}</b>
          {r.code && <pre className="code">{r.code}</pre>}
          {r.correct
            ? <span className="pill good">Correct</span>
            : r.correctIndex == null
              ? <span><span className="pill bad">Incorrect</span> <span className="small muted">The answer is hidden for scored tests. Practise this chapter to see it.</span></span>
              : <span><span className="pill bad">Incorrect</span> Correct answer: {r.options[r.correctIndex]}</span>}
          <br /><span className="small muted">{r.explanation}</span>
          <ReportButton id={r.questionId} />
        </div>
      ))}
      <div className="row">
        <button className="btn" onClick={onRetake}>Retake</button>
        <Link className="btn ghost" to={`/topic/${topicId}`}>Back to topic</Link>
        <Link className="btn ghost" to="/">Dashboard</Link>
      </div>
    </div>
  );
}
