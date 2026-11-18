import { Link, useParams } from 'react-router-dom';
import { api } from '../api.js';
import { Async, Bar, Percent, useFetch } from '../components/ui.jsx';
import Markdown from '../components/Markdown.jsx';
import { TopicVideos } from '../components/Videos.jsx';

const LEVEL_LABEL = { BEGINNER: 'Beginner', INTERMEDIATE: 'Intermediate', ADVANCED: 'Advanced' };
const LEVEL_HINT = {
  BEGINNER: 'Syntax and basic ideas',
  INTERMEDIATE: 'Reading and tracing code',
  ADVANCED: 'Tricky cases, like in tests and interviews',
};
const LEVEL_WEIGHT = { BEGINNER: 20, INTERMEDIATE: 30, ADVANCED: 50 };

const enc = encodeURIComponent;

/**
 * One topic: handout notes, then either the level tests and chapter-wise practice (topics with levels)
 * or a single quiz button (topics without levels).
 */
export default function TopicPage() {
  const { topicId } = useParams();
  const state = useFetch(() => api.topic(topicId), [topicId]);
  return <Async state={state}>{(t) => <Topic t={t} />}</Async>;
}

function Topic({ t }) {
  const hasLevels = t.levels.length > 0;
  return (
    <div className="stack">
      <div>
        <Link to="/practice" className="small">&larr; All topics</Link>
        <h2>{t.name}</h2>
        <p className="muted">{t.blurb}</p>
        <p className="small">Topic score: <Percent value={t.latestPercent} /></p>
      </div>

      {t.handout ? (
        <details className="card handout" open>
          <summary><b>Handout</b></summary>
          <div className="row noprint" style={{ margin: '8px 0' }}>
            <button type="button" className="btn ghost small" onClick={() => window.print()}>Print or save as PDF</button>
          </div>
          <Markdown text={t.handout} />
        </details>
      ) : (
        <details className="card" open={!hasLevels}>
          <summary><b>Handout notes</b></summary>
          <ul>{t.notes.map((n) => <li key={n}>{n}</li>)}</ul>
        </details>
      )}

      <TopicVideos topicId={t.id} />

      {!hasLevels && (
        <div className="card row between">
          <span>{t.questionCount} questions</span>
          <Link className="btn" to={`/quiz/${t.id}`}>{t.latestPercent == null ? 'Start quiz' : 'Retake quiz'}</Link>
        </div>
      )}

      {hasLevels && (
        <>
          <div>
            <h3>Level tests</h3>
            <p className="muted small">
              Each test is a random set of 15 questions from that level, so a retake is different.
              Your topic score counts all three levels (Beginner 20%, Intermediate 30%, Advanced 50%).
            </p>
          </div>
          <div className="grid g3">
            {t.levels.map((l) => (
              <div className="card topic" key={l.level}>
                <div>
                  <span className="tag">{LEVEL_WEIGHT[l.level]}% of score</span>
                  <h3>{LEVEL_LABEL[l.level]}</h3>
                  <p className="muted small">{LEVEL_HINT[l.level]}</p>
                  <p className="small">{l.questionCount} questions &middot; Latest: <Percent value={l.latestPercent} /></p>
                  {l.latestPercent != null && <Bar percent={l.latestPercent} />}
                </div>
                <Link className="btn small" to={`/quiz/${t.id}?level=${l.level}`}>
                  {l.latestPercent == null ? 'Start test' : 'Retake test'}
                </Link>{' '}
                <Link className="btn ghost small" to={`/mock/${t.id}?level=${l.level}`}>Timed mock</Link>
              </div>
            ))}
          </div>

          <div>
            <h3>Practice by chapter</h3>
            <p className="muted small">
              Practice does not change your score. Take the whole chapter, or only one level of it.
            </p>
          </div>
          <div className="stack">
            {t.sections.map((s, idx) => (
              <div className="card sec" key={s.name}>
                <div><b>{idx + 1}. {s.name}</b> <span className="muted small">&middot; {s.questionCount} questions</span></div>
                <div className="row wrapRow">
                  <Link className="btn small" to={`/quiz/${t.id}?section=${enc(s.name)}`}>All levels</Link>
                  {t.levels.map((l) => (
                    <Link key={l.level} className="btn ghost small"
                      to={`/quiz/${t.id}?section=${enc(s.name)}&level=${l.level}`}>
                      {LEVEL_LABEL[l.level]}
                    </Link>
                  ))}
                </div>
              </div>
            ))}
          </div>
        </>
      )}
    </div>
  );
}
