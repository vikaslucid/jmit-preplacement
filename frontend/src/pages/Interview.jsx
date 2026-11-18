import { useState } from 'react';

// Static guidance for now. A later version can move these into the database so faculty can edit them.
const QUESTIONS = [
  ['Tell me about yourself.', 'Present role, relevant background, why this job. Aim for 60 to 90 seconds.'],
  ['Why should we hire you?', 'Match two or three of your strongest skills to the job description, with one example.'],
  ['Describe a project you built.', 'Say the problem, your part, the tools, and one thing that went wrong and how you fixed it.'],
  ['Tell me about a time you worked in a team.', 'Use STAR. Name your own contribution, not only the team outcome.'],
  ['What is your biggest weakness?', 'Pick a real, work-related one and describe the steps you are taking.'],
  ['Where do you see yourself in five years?', 'Show a learning direction that fits the role. Avoid naming a competitor or a job title.'],
];

const PARTS = [
  ['situation', 'Situation', 'Where and when? What was the context?'],
  ['task', 'Task', 'What were you responsible for?'],
  ['action', 'Action', 'What did you personally do?'],
  ['result', 'Result', 'What changed? Use a number if you can.'],
];

/** STAR answer builder (runs entirely in the browser) and a list of common questions. */
export default function Interview() {
  const [parts, setParts] = useState({ situation: '', task: '', action: '', result: '' });
  const [answer, setAnswer] = useState(null);
  const [copied, setCopied] = useState(false);

  function build() {
    const values = PARTS.map(([k]) => parts[k].trim());
    if (values.some((v) => !v)) {
      setAnswer({ error: 'Please fill in all four boxes first.' });
      return;
    }
    const text = values.map((v) => (/[.!?]$/.test(v) ? v : `${v}.`)).join(' ');
    const words = text.split(/\s+/).length;
    setAnswer({ text, words, seconds: Math.round((words / 130) * 60) });
  }

  async function copy() {
    try {
      await navigator.clipboard.writeText(answer.text);
      setCopied(true);
      setTimeout(() => setCopied(false), 1800);
    } catch { /* clipboard blocked: the text is on screen to select */ }
  }

  return (
    <div className="stack">
      <div>
        <h2>Interview preparation</h2>
        <p className="muted">Build a STAR answer, then rehearse it aloud. Common questions are below.</p>
      </div>
      <div className="grid g2">
        <div className="card stack">
          <h3>STAR answer builder</h3>
          {PARTS.map(([key, label, hint]) => (
            <div key={key}>
              <label htmlFor={`star-${key}`}>{label}</label>
              <textarea id={`star-${key}`} value={parts[key]} placeholder={hint}
                onChange={(e) => setParts((p) => ({ ...p, [key]: e.target.value }))} />
            </div>
          ))}
          <div><button className="btn" onClick={build}>Build my answer</button></div>
        </div>
        <div className="card stack">
          <h3>Your answer</h3>
          {!answer && <p className="muted">Fill in the four boxes and choose Build my answer. The result appears here.</p>}
          {answer?.error && <p className="err" role="alert">{answer.error}</p>}
          {answer?.text && (
            <>
              <p>{answer.text}</p>
              <p className="small muted">
                {answer.words} words, about {answer.seconds} seconds when spoken. Aim for 90 to 120 seconds.
              </p>
              <div><button className="btn ghost small" onClick={copy}>{copied ? 'Copied' : 'Copy answer'}</button></div>
            </>
          )}
        </div>
      </div>
      <div className="card">
        <h3>Common questions</h3>
        {QUESTIONS.map(([q, tip]) => (
          <details key={q}>
            <summary>{q}</summary>
            <p style={{ marginTop: 6 }}>{tip}</p>
          </details>
        ))}
      </div>
    </div>
  );
}
