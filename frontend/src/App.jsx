import { Link, Navigate, NavLink, Outlet, Route, Routes, useLocation } from 'react-router-dom';
import { useAuth } from './auth.jsx';
import Login from './pages/Login.jsx';
import Dashboard from './pages/Dashboard.jsx';
import Practice from './pages/Practice.jsx';
import Quiz, { MockQuiz } from './pages/Quiz.jsx';
import TopicPage from './pages/TopicPage.jsx';
import Interview from './pages/Interview.jsx';
import Lessons from './pages/Lessons.jsx';
import Cohort from './pages/Cohort.jsx';
import Manage from './pages/Manage.jsx';
import Hod from './pages/Hod.jsx';
import Audit from './pages/Audit.jsx';
import Hiring from './pages/Hiring.jsx';
import Coding from './pages/Coding.jsx';
import CodingProblem from './pages/CodingProblem.jsx';
import Report from './pages/Report.jsx';
import Placements from './pages/Placements.jsx';
import ForcePassword from './components/ForcePassword.jsx';
import StudentDetail from './pages/StudentDetail.jsx';
import Privacy from './pages/Privacy.jsx';
import Forgot from './pages/Forgot.jsx';
import Reset from './pages/Reset.jsx';
import { api } from './api.js';
import { useActivity } from './useActivity.js';
import Account from './pages/Account.jsx';
import Notices from './pages/Notices.jsx';
import { useEffect, useState } from 'react';

/** Lets in only logged-in users, and only those with an allowed role. */
function Protected({ roles }) {
  const { user, loading } = useAuth();
  if (loading) return <p className="wrap pad muted">Loading…</p>;
  if (!user) return <Navigate to="/login" replace />;
  if (roles && !roles.includes(user.role)) return <Navigate to={home(user)} replace />;
  return <Outlet />;
}

const STAFF = ['FACULTY', 'HOD']; // FACULTY is shown as "Mentor"
const ROLE_LABEL = { STUDENT: 'Student', FACULTY: 'Mentor', HOD: 'Super Admin', VIEWER: 'Department Admin' };
const home = (user) => (user.role === 'STUDENT' ? '/' : user.role === 'HOD' || user.role === 'VIEWER' ? '/hod' : '/cohort');

/** Header, role-aware menu and the page body. */
function Shell() {
  const { user, logout, refresh, reload } = useAuth();
  useActivity(Boolean(user), refresh);
  const links = user.role === 'HOD'
    ? [['/hod', 'Department'], ['/notices', 'Notices'], ['/coding', 'Coding'], ['/hiring', 'TCS & Infosys'], ['/placements', 'Placements'], ['/report', 'Reports'], ['/manage', 'Questions'], ['/lessons', 'Video lessons'], ['/audit', 'Audit log']]
    : user.role === 'VIEWER'
    ? [['/hod', 'Department'], ['/notices', 'Notices'], ['/coding', 'Coding'], ['/hiring', 'TCS & Infosys'], ['/placements', 'Placements'], ['/report', 'Reports'], ['/lessons', 'Video lessons']]
    : user.role === 'FACULTY'
    ? [['/cohort', 'My mentees'], ['/notices', 'Notices'], ['/coding', 'Coding'], ['/hiring', 'TCS & Infosys'], ['/placements', 'Placements'], ['/manage', 'Questions'], ['/lessons', 'Video lessons']]
    : [['/', 'Dashboard'], ['/practice', 'Practice'], ['/interview', 'Interview prep'], ['/hiring', 'TCS & Infosys'], ['/notices', 'Notices'], ['/coding', 'Coding'], ['/placements', 'My offers'], ['/lessons', 'Video lessons']];
  // Number of notices posted since this person last opened the board (shown on the menu tab).
  const [newNotices, setNewNotices] = useState(0);
  const here = useLocation().pathname;
  useEffect(() => {
    if (here === '/notices') { setNewNotices(0); return; }
    api.noticeCount().then((r) => setNewNotices(r.newCount)).catch(() => {});
  }, [here]);
  return (
    <>
      <header className="top">
        <div className="wrap row between">
          <div className="row" style={{ gap: 10 }}>
            <img src="logo.jpg" alt="JMIT logo" className="logo" width="40" height="40" />
            <div className="brand"><b>JMIT Pre-Placement</b><span>{user.department || (user.role === 'HOD' ? 'All departments' : 'JMIT')}</span></div>
          </div>
          <div className="row">
            <NavLink to="/account" className="who">{user.name}<small>{ROLE_LABEL[user.role]}</small></NavLink>
            <button className="btn light small" onClick={logout}>Log out</button>
          </div>
        </div>
      </header>
      <nav className="tabs" aria-label="Sections">
        <div className="wrap">
          {links.map(([to, label]) => (
            <NavLink key={to} to={to} end={to === '/'}>
              {label}{to === '/notices' && newNotices > 0 && <span className="pill" style={{ marginLeft: 6 }}>{newNotices}</span>}
            </NavLink>
          ))}
        </div>
      </nav>
      <main className="wrap pad">
        {user.passwordChangeNeeded ? (
          <ForcePassword onDone={reload} />
        ) : user.consentNeeded ? (
          <div className="card stack">
            <h3>Before you continue</h3>
            <p>Please read the <Link to="/privacy" target="_blank">privacy notice</Link>. It explains what is stored about you and who can see it.</p>
            <button className="btn" onClick={async () => { await api.consent(); await reload(); }}>I have read it and agree</button>
          </div>
        ) : <Outlet />}
      </main>
    </>
  );
}

export default function App() {
  const { user } = useAuth();
  return (
    <Routes>
      <Route path="/privacy" element={<Privacy />} />
      <Route path="/forgot" element={<Forgot />} />
      <Route path="/reset" element={<Reset />} />
      <Route path="/login" element={user ? <Navigate to={home(user)} replace /> : <Login />} />
      <Route element={<Protected />}>
        <Route element={<Shell />}>
          <Route path="/lessons" element={<Lessons />} />
          <Route path="/notices" element={<Notices />} />
          <Route path="/placements" element={<Placements />} />
          <Route path="/hiring" element={<Hiring />} />
          <Route path="/coding" element={<Coding />} />
          <Route path="/coding/:id" element={<CodingProblem />} />
          <Route path="/account" element={<Account />} />
          <Route element={<Protected roles={['STUDENT']} />}>
            <Route path="/" element={<Dashboard />} />
            <Route path="/practice" element={<Practice />} />
            <Route path="/topic/:topicId" element={<TopicPage />} />
            <Route path="/quiz/:topicId" element={<Quiz />} />
            <Route path="/mock/:topicId" element={<MockQuiz />} />
            <Route path="/interview" element={<Interview />} />
          </Route>
          <Route element={<Protected roles={STAFF} />}>
            <Route path="/cohort" element={<Cohort />} />
            <Route path="/manage" element={<Manage />} />
          </Route>
          <Route element={<Protected roles={[...STAFF, 'VIEWER']} />}>
            <Route path="/student/:id" element={<StudentDetail />} />
          </Route>
          <Route element={<Protected roles={['HOD', 'VIEWER']} />}>
            <Route path="/hod" element={<Hod />} />
            <Route path="/report" element={<Report />} />
          </Route>
          <Route element={<Protected roles={['HOD']} />}>
            <Route path="/audit" element={<Audit />} />
          </Route>
        </Route>
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
