import { Link } from 'react-router-dom';

/**
 * The privacy notice shown at registration. Edit the text here (and the contact line) to match the college's policy.
 * It describes what the app actually does, so keep it in step with the code.
 */
export default function Privacy() {
  return (
    <div className="auth" style={{ maxWidth: 720 }}>
      <h1>Privacy notice</h1>
      <div className="card stack">
        <p><b>Who runs this.</b> JMIT runs this practice platform for its students.</p>
        <p><b>What we keep.</b> Your name, email, batch, a scrambled (hashed) password, your quiz answers and scores,
          the times you log in, an optional WhatsApp number (only if you add it), and the total time you use the app. We do not use advertising or tracking services.</p>
        <p><b>Why.</b> To show you your progress, let your mentor guide you, and help the department improve placement preparation.</p>
        <p><b>Who can see it.</b> You can. Your mentor and the programme admin can see your scores, last login and
          time spent. Other mentors cannot. Mentors may also keep follow-up notes about you. They are not shown in the app, but they are included if you download a copy of your data.</p>
        <p><b>Your choices.</b> From the Account page you can download everything we hold about you, change your
          password, change or remove your WhatsApp number and turn reminders off, or ask your mentor or the department to correct or delete your account. Students cannot delete their own account or history, because the department manages these records.</p>
        <p><b>How long.</b> Until the department removes your account, for example when you leave the programme.</p>
        <p><b>Security.</b> Passwords are stored hashed, logins are limited after repeated wrong passwords, and changes made by staff are recorded.</p>
        <p className="small muted">Questions or requests: contact your department or the placement cell at JMIT (college to add contact email here).</p>
      </div>
      <p style={{ marginTop: 12 }}><Link to="/login">Back to login</Link></p>
    </div>
  );
}
