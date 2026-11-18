import { Link } from 'react-router-dom';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import NoticeStrip from '../components/NoticeStrip.jsx';
import { Async, BandPill, Bar, Icon, Percent, Ring, useFetch } from '../components/ui.jsx';

/** Student home: readiness, streak and weekly goal, level, badges, progress by track, recent attempts. */
export default function Dashboard() {
  const state = useFetch(() => api.dashboard(), []);
  return <Async state={state}>{(d) => <DashboardView d={d} />}</Async>;
}

function greeting() {
  const h = new Date().getHours();
  return h < 12 ? 'Good morning' : h < 17 ? 'Good afternoon' : 'Good evening';
}

function DashboardView({ d }) {
  const { user } = useAuth();
  const r = d.rewards;
  const first = (user?.name || '').split(' ')[0];
  const tech = d.topics.filter((t) => t.track === 'TECHNICAL' && !t.examPrep);
  const soft = d.topics.filter((t) => t.track === 'SOFT_SKILLS' && !t.examPrep);
  const exam = d.topics.filter((t) => t.examPrep);
  const weakest = d.topics.find((t) => t.code === d.nextSuggestedTopicCode);
  const last = d.recentAttempts[0];
  const lastTopic = last && d.topics.find((t) => t.code === last.topicCode);
  const goalDone = r.weekAttempts >= r.weeklyGoal;
  const earned = r.badges.filter((b) => b.earned).length;
  const row = (t, tone) => (
    <Link className="topic toplink" to={`/topic/${t.topicId}`} key={t.code}>
      <div className="t"><span>{t.name}</span><Percent value={t.latestPercent} /></div>
      <Bar percent={t.latestPercent || 0} tone={tone} />
    </Link>
  );

  return (
    <div className="stack">
      <section className="herocard">
        <Ring value={d.readiness} tone="dark" size={148} />
        <div className="stack">
          <div>
            <span className="eyebrow">{greeting()}{first ? `, ${first}` : ''}</span>
            <h2>{d.readiness >= 70 ? 'You are placement-ready. Keep it sharp.' : 'Let us raise your placement readiness.'}</h2>
          </div>
          <div className="row wrapRow">
            <BandPill band={d.band} />
            {user?.mentorName && <span className="chip">Mentor: {user.mentorName}</span>}
            <span className="chip">Technical 60% + Non-technical 40%</span>
          </div>
          <div className="row wrapRow">
            {lastTopic ? (
              <Link className="btn gold" to={`/topic/${lastTopic.topicId}`}><Icon name="play" size={16} /> Continue {lastTopic.name}</Link>
            ) : weakest && (
              <Link className="btn gold" to={`/topic/${weakest.topicId}`}><Icon name="play" size={16} /> Start with {weakest.name}</Link>
            )}
            {weakest && lastTopic && weakest.code !== lastTopic.code && (
              <Link className="btn ghostlight" to={`/topic/${weakest.topicId}`}>Weakest: {weakest.name}</Link>
            )}
          </div>
        </div>
      </section>

      <div className="grid g3 stats">
        <div className="card stat">
          <span className={`ico ${r.streakDays > 0 ? 'hot' : ''}`}><Icon name="flame" size={24} /></span>
          <div>
            <b className="num big">{r.streakDays}</b> <span className="muted">day streak</span>
            <div className="small muted">
              {r.practisedToday ? 'Done for today. See you tomorrow.' : r.streakDays > 0 ? 'Finish a quiz today to keep it.' : 'Finish a quiz to start a streak.'}
              {r.longestStreak > r.streakDays && ` Best: ${r.longestStreak}.`}
            </div>
          </div>
        </div>
        <div className="card stat">
          <span className="ico"><Icon name="bolt" size={24} /></span>
          <div style={{ flex: 1 }}>
            <div><b className="num big">Level {r.level}</b> <span className="muted num">{r.xp} points</span></div>
            <Bar percent={Math.round((100 * r.xpIntoLevel) / r.xpForNextLevel)} />
            <div className="small muted">{r.xpForNextLevel - r.xpIntoLevel} points to level {r.level + 1}</div>
          </div>
        </div>
        <div className="card stat">
          <span className={`ico ${goalDone ? 'done' : ''}`}><Icon name={goalDone ? 'check' : 'target'} size={24} /></span>
          <div style={{ flex: 1 }}>
            <div><b className="num big">{Math.min(r.weekAttempts, r.weeklyGoal)}/{r.weeklyGoal}</b> <span className="muted">quizzes this week</span></div>
            <Bar percent={Math.min(100, Math.round((100 * r.weekAttempts) / r.weeklyGoal))} />
            <div className="small muted">{goalDone ? 'Weekly goal reached.' : 'Your weekly goal resets on Monday.'}</div>
          </div>
        </div>
      </div>

      <NoticeStrip />

      <div className="grid g2">
        <div className="card stack">
          <div className="row between"><h3>Technical</h3><span className="num">{d.technicalPercent}%</span></div>
          {tech.map((t) => row(t))}
        </div>
        <div className="card stack">
          <div className="row between"><h3>Non-technical</h3><span className="num">{d.softSkillsPercent}%</span></div>
          {soft.map((t) => row(t, 'soft'))}
        </div>
      </div>

      {exam.length > 0 && (
        <div className="card stack">
          <div className="row between"><h3>Exam preparation</h3><Link className="small" to="/practice">All topics</Link></div>
          <p className="small muted">GATE, banking and government exam practice. These topics are not counted in your placement readiness.</p>
          <div className="grid g2">{exam.map((t) => row(t))}</div>
        </div>
      )}

      <div className="card stack">
        <div className="row between"><h3><Icon name="trophy" size={18} /> Badges</h3><span className="muted small">{earned} of {r.badges.length} earned</span></div>
        <div className="badges">
          {r.badges.map((b) => (
            <div key={b.code} className={`badge ${b.earned ? 'on' : 'off'}`} title={b.description}>
              <span className="medal"><Icon name={b.earned ? 'trophy' : 'lock'} size={20} /></span>
              <b>{b.name}</b>
              <span className="small">{b.description}</span>
            </div>
          ))}
        </div>
      </div>

      <div className="card">
        <h3>Recent attempts</h3>
        {d.recentAttempts.length === 0 ? (
          <p className="muted">No attempts yet. Start with a quiz from Practice.</p>
        ) : (
          <div className="scroll">
            <table>
              <thead><tr><th>Topic</th><th>Score</th><th>Date</th></tr></thead>
              <tbody>
                {d.recentAttempts.map((a) => (
                  <tr key={a.id}>
                    <td>{a.topicName}</td>
                    <td className="num">{a.score} / {a.total}</td>
                    <td className="num">{new Date(a.takenAt).toLocaleDateString()}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
