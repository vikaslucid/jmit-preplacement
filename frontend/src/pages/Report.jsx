import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import { Async, useFetch } from '../components/ui.jsx';

const lpa = (v) => (v == null ? '-' : `${Number(v).toFixed(2)} LPA`);

/**
 * A one-page-per-department summary for management (placement cell, NAAC/NBA files).
 * "Print / Save as PDF" uses the browser's own print dialog, so the PDF is exactly what is on screen.
 */
async function load(user) {
  const [depts, stats] = await Promise.all([api.departments(), api.placementStats()]);
  const rows = await Promise.all(depts.map(async (d) => {
    const [cohort, mentors] = await Promise.all([api.hodCohort({ departmentId: d.id, size: 1 }), api.hodMentors(d.id)]);
    return { d, insights: cohort.insights, mentors, placement: stats.departments.find((x) => x.department === d.code) };
  }));
  return { rows, total: stats.total, scopeAll: user.role === 'HOD' };
}

export default function Report() {
  const { user } = useAuth();
  const state = useFetch(() => load(user), []);
  const today = new Date().toLocaleDateString('en-IN', { day: 'numeric', month: 'long', year: 'numeric' });

  return (
    <div className="stack report">
      <div className="row noprint" style={{ justifyContent: 'space-between', flexWrap: 'wrap', gap: 8 }}>
        <h2>Reports</h2>
        <div className="row" style={{ gap: 8 }}>
          <button className="btn ghost small" onClick={() => api.downloadCsv('/hod/cohort.csv', 'students.csv')}>Students (Excel)</button>
          <button className="btn ghost small" onClick={() => api.downloadCsv('/hod/placements.csv', 'placements.csv')}>Placements (Excel)</button>
          <button className="btn small" onClick={() => window.print()}>Print / Save as PDF</button>
        </div>
      </div>
      <Async state={state}>
        {({ rows, total, scopeAll }) => (
          <>
            <div className="card stack">
              <h2 style={{ margin: 0 }}>JMIT Pre-Placement Program: {scopeAll ? 'College' : 'Department'} summary</h2>
              <p className="small muted">Prepared {today}</p>
              {scopeAll && <p><b>{total.placedStudents}</b> of <b>{total.students}</b> students placed ({total.placementPercent}%) · average {lpa(total.averageLpa)} · highest {lpa(total.highestLpa)}</p>}
            </div>
            {rows.map(({ d, insights: i, mentors, placement: p }) => (
              <div className="card stack" key={d.id} style={{ breakInside: 'avoid' }}>
                <h3 style={{ margin: 0 }}>{d.name} ({d.code})</h3>
                <table>
                  <tbody>
                    <tr><td>Students</td><td className="num">{i.students}</td><td>Average readiness</td><td className="num">{i.averageReadiness} / 100</td></tr>
                    <tr><td>Interview-ready</td><td className="num">{i.interviewReady}</td><td>Inactive 7+ days</td><td className="num">{i.inactive7}</td></tr>
                    <tr><td>Never logged in</td><td className="num">{i.neverLoggedIn}</td><td>Not started a quiz</td><td className="num">{i.notStarted}</td></tr>
                    <tr><td>Students placed</td><td className="num">{p ? `${p.placedStudents} (${p.placementPercent}%)` : '-'}</td><td>Average / highest package</td><td className="num">{p ? `${lpa(p.averageLpa)} / ${lpa(p.highestLpa)}` : '-'}</td></tr>
                    <tr><td>Top recruiters</td><td colSpan={3}>{p && p.topCompanies.length ? p.topCompanies.map((c) => `${c.company} (${c.offers})`).join(', ') : '-'}</td></tr>
                  </tbody>
                </table>
                {mentors.length > 0 && (
                  <table>
                    <thead><tr><th>Mentor</th><th>Mentees</th><th>Average readiness</th></tr></thead>
                    <tbody>{mentors.filter((m) => m.role === 'FACULTY').map((m) => (
                      <tr key={m.id}><td>{m.name}</td><td className="num">{m.menteeCount}</td><td className="num">{m.menteeCount ? `${m.averageReadiness} / 100` : '-'}</td></tr>))}</tbody>
                  </table>
                )}
              </div>
            ))}
          </>
        )}
      </Async>
    </div>
  );
}
