import { useState } from 'react';
import { api } from '../api.js';
import { Async, useFetch } from './ui.jsx';
import { useAuth } from '../auth.jsx';

/** One lesson: a title, an optional teacher note, a responsive player and a link to open it on YouTube. */
export function VideoCard({ v, onRemove }) {
  return (
    <div className="card stack">
      <div className="row between">
        <div><b>{v.title}</b>{v.kind === 'PLAYLIST' && <span className="pill plain" style={{ marginLeft: 8 }}>Playlist</span>}</div>
        {onRemove && <button className="btn ghost small" onClick={() => onRemove(v)}>Remove</button>}
      </div>
      {v.note && <p className="muted small">{v.note}</p>}
      <div className="player">
        <iframe src={v.embedUrl} title={v.title} loading="lazy" referrerPolicy="strict-origin-when-cross-origin"
          allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture"
          allowFullScreen />
      </div>
      <a className="small" href={v.watchUrl} target="_blank" rel="noreferrer">Open on YouTube</a>
    </div>
  );
}

/** The "Video lessons" block on a topic page. Shows nothing when the topic has no videos yet. */
export function TopicVideos({ topicId }) {
  const state = useFetch(() => api.topicVideos(topicId), [topicId]);
  return (
    <Async state={state}>
      {(list) => list.length === 0 ? null : (
        <div className="stack">
          <h3>Video lessons</h3>
          <div className="grid g2">{list.map((v) => <VideoCard key={v.id} v={v} />)}</div>
        </div>
      )}
    </Async>
  );
}

/** Faculty form: pick a topic, paste any YouTube link, give it a title. */
export function AddVideo({ topics, onAdded }) {
  const [form, setForm] = useState({ topicId: topics[0]?.id, url: '', title: '', note: '' });
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  async function submit(e) {
    e.preventDefault();
    setError(''); setBusy(true);
    try {
      await api.videoAdd({ ...form, topicId: Number(form.topicId) });
      setForm({ ...form, url: '', title: '', note: '' });
      onAdded();
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <form className="card stack" onSubmit={submit}>
      <h3>Add a YouTube lesson</h3>
      <div>
        <label htmlFor="vTopic">Topic</label>
        <select id="vTopic" value={form.topicId} onChange={set('topicId')}>
          {topics.map((t) => <option key={t.id} value={t.id}>{t.name}</option>)}
        </select>
      </div>
      <div>
        <label htmlFor="vUrl">YouTube link (video or playlist)</label>
        <input type="text" id="vUrl" value={form.url} onChange={set('url')} placeholder="https://www.youtube.com/watch?v=..." required />
      </div>
      <div>
        <label htmlFor="vTitle">Title shown to students</label>
        <input type="text" id="vTitle" value={form.title} onChange={set('title')} maxLength={200} required />
      </div>
      <div>
        <label htmlFor="vNote">Note for students (optional)</label>
        <input type="text" id="vNote" value={form.note} onChange={set('note')} maxLength={500} placeholder="e.g. Watch lectures 1 to 5 first" />
      </div>
      {error && <p className="err" role="alert">{error}</p>}
      <button className="btn" disabled={busy}>{busy ? 'Adding...' : 'Add lesson'}</button>
    </form>
  );
}

/** Videos grouped by topic. Faculty also get the add form and Remove buttons. */
export function VideoLibrary() {
  const { user } = useAuth();
  const faculty = user.role !== 'STUDENT'; // mentors and the HOD
  const topics = useFetch(() => api.topics(), []);
  const videos = useFetch(() => api.videos(), []);

  async function remove(v) {
    if (!window.confirm(`Remove "${v.title}"? Students will no longer see it.`)) return;
    try { await api.videoRemove(v.id); videos.reload(); } catch (e) { alert(e.message); }
  }

  return (
    <Async state={topics}>
      {(tl) => (
        <Async state={videos}>
          {(vl) => {
            const groups = tl.map((t) => [t, vl.filter((v) => v.topicId === t.id)]).filter(([, l]) => l.length > 0);
            return (
              <div className="stack">
                {faculty && <AddVideo topics={tl} onAdded={videos.reload} />}
                {groups.length === 0 && (
                  <p className="muted">{faculty ? 'No lessons yet. Add the first one above.' : 'No video lessons have been added yet. Check back soon.'}</p>
                )}
                {groups.map(([t, list]) => (
                  <div className="stack" key={t.id}>
                    <h3>{t.name}</h3>
                    <div className="grid g2">
                      {list.map((v) => <VideoCard key={v.id} v={v} onRemove={faculty ? remove : null} />)}
                    </div>
                  </div>
                ))}
              </div>
            );
          }}
        </Async>
      )}
    </Async>
  );
}
