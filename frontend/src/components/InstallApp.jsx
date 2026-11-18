import { useEffect, useState } from 'react';

/** "Install this app" card. Chrome/Edge/Android offer it through an event; iPhone needs Share > Add to Home Screen. */
export default function InstallApp() {
  const [evt, setEvt] = useState(null);
  const [done, setDone] = useState(false);
  const standalone = window.matchMedia && window.matchMedia('(display-mode: standalone)').matches;
  const ios = /iphone|ipad|ipod/i.test(navigator.userAgent);

  useEffect(() => {
    const on = (e) => { e.preventDefault(); setEvt(e); };
    window.addEventListener('beforeinstallprompt', on);
    window.addEventListener('appinstalled', () => setDone(true));
    return () => window.removeEventListener('beforeinstallprompt', on);
  }, []);

  if (standalone || done) return null;
  if (!evt && !ios) return null;
  return (
    <div className="card stack">
      <h3>Install this app</h3>
      {evt ? (
        <>
          <p className="small muted">Add it to your home screen: opens like an app, full screen, and loads faster.</p>
          <button className="btn" onClick={async () => { evt.prompt(); await evt.userChoice; setEvt(null); }}>Install</button>
        </>
      ) : (
        <p className="small muted">On iPhone: tap the Share button, then "Add to Home Screen".</p>
      )}
    </div>
  );
}
