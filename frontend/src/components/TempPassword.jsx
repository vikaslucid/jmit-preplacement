/** Shown once after an account is created, so the creator can pass the temporary password on. */
export default function TempPassword({ email, password, onClose, title = 'Account created' }) {
  return (
    <div className="card stack" role="status">
      <b>{title}</b>
      <p className="small">
        Give these login details to the person. The password is shown only now and is not stored in a readable form.
        They can change it from their name at the top of the page.
      </p>
      <p className="mono">{email}<br />{password}</p>
      <button className="btn ghost small" type="button" onClick={onClose}>Done</button>
    </div>
  );
}
