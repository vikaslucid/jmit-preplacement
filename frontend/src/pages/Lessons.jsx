import { VideoLibrary } from '../components/Videos.jsx';

/** Video lessons. Videos are YouTube links added by faculty, so the app stores and hosts no video files. */
export default function Lessons() {
  return (
    <div className="stack">
      <div>
        <h2>Video lessons</h2>
        <p className="muted small">Short lessons chosen by your faculty. They also appear on each topic's page.</p>
      </div>
      <VideoLibrary />
    </div>
  );
}
