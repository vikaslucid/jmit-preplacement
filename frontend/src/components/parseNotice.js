/**
 * Reads the text of a company's placement email and guesses the notice fields.
 * Pure text rules, no network and no AI: it runs in the browser, so nothing is sent anywhere until the person
 * checks the fields and clicks Post. It returns only what it found; anything missing is left for the person.
 */

const MONTHS = { jan: 1, feb: 2, mar: 3, apr: 4, may: 5, jun: 6, jul: 7, aug: 8, sep: 9, sept: 9, oct: 10, nov: 11, dec: 12,
  january: 1, february: 2, march: 3, april: 4, june: 6, july: 7, august: 8, september: 9, october: 10, november: 11, december: 12 };

const pad = (n) => String(n).padStart(2, '0');
const iso = (y, m, d) => {
  if (y < 100) y += 2000;
  const dt = new Date(Date.UTC(y, m - 1, d));
  if (dt.getUTCFullYear() !== y || dt.getUTCMonth() !== m - 1 || dt.getUTCDate() !== d) return null; // e.g. 31 Feb
  return `${y}-${pad(m)}-${pad(d)}`;
};

/** Finds the first date in a piece of text. Day comes before month (Indian style) in all-number dates. */
export function findDate(text, defaultYear = new Date().getFullYear()) {
  if (!text) return null;
  let m = text.match(/\b(\d{4})-(\d{1,2})-(\d{1,2})\b/);
  if (m) return iso(+m[1], +m[2], +m[3]);
  m = text.match(/\b(\d{1,2})[/.-](\d{1,2})[/.-](\d{4}|\d{2})\b/);
  if (m) return iso(+m[3], +m[2], +m[1]);
  m = text.match(/\b(\d{1,2})(?:st|nd|rd|th)?[\s,-]+(?:of\s+)?([A-Za-z]{3,9})\.?,?(?:[\s,-]+(\d{4}))?\b/);
  if (m && MONTHS[m[2].toLowerCase()]) return iso(m[3] ? +m[3] : defaultYear, MONTHS[m[2].toLowerCase()], +m[1]);
  m = text.match(/\b([A-Za-z]{3,9})\.?\s+(\d{1,2})(?:st|nd|rd|th)?,?(?:\s+(\d{4}))?\b/);
  if (m && MONTHS[m[1].toLowerCase()]) return iso(m[3] ? +m[3] : defaultYear, MONTHS[m[1].toLowerCase()], +m[2]);
  return null;
}

const FREE_MAIL = /^(gmail|yahoo|outlook|hotmail|rediffmail|icloud|proton|protonmail|live|jmit)\b/i;

/** The value after a label such as "Role:" on the same line. Tries each label in turn. */
function afterLabel(lines, labels) {
  const re = new RegExp(`^\\s*(?:[-*•]\\s*)?(?:${labels.join('|')})\\s*[:\\-–]\\s*(.+)$`, 'i');
  for (const l of lines) {
    const m = l.match(re);
    if (m && m[1].trim()) return m[1].trim();
  }
  return null;
}

const trimTo = (s, n) => (s && s.length > n ? `${s.slice(0, n - 1).trim()}…` : s);

export function parseNotice(raw, today = new Date()) {
  const result = {};
  if (!raw || !raw.trim()) return { fields: result, found: [], missing: [] };
  const year = today.getFullYear();

  const all = raw.replace(/\r/g, '').split('\n').map((l) => l.replace(/^[>\s]+/, '').trim());
  const headerRe = /^(from|to|cc|bcc|sent|date|subject|reply-to)\s*:/i;
  const subject = (all.find((l) => /^subject\s*:/i.test(l)) || '').replace(/^subject\s*:\s*/i, '').replace(/^((re|fwd?)\s*:\s*)+/i, '').trim();
  const lines = all.filter((l) => !headerRe.test(l));
  const body = lines.join('\n').replace(/\n{3,}/g, '\n\n').trim();
  // sentences, so that one line with two dates ("apply by X ... test on Y") is read one date at a time
  const units = lines.flatMap((l) => l.split(/(?<=[.!?])\s+(?=[A-Z])/));
  const dateAfter = (unit, re) => { const m = unit.match(re); return m ? findDate(unit.slice(m.index), year) : null; };


  // company
  let company = afterLabel(lines, ['company(?: name)?', 'organi[sz]ation', 'employer', 'hiring company', 'client']);
  if (!company) {
    const m = body.match(/(?:on behalf of|from)\s+([A-Z][\w&.,'-]*(?:\s+[A-Z&][\w&.,'-]*){0,4})/)
      || body.match(/\b([A-Z][\w&.'-]*(?:\s+[A-Z&][\w&.'-]*){0,3})\s+(?:is|are)\s+(?:hiring|conducting|organi[sz]ing|visiting|looking|pleased|inviting|recruiting)/)
      || body.match(/\b(?:drive|hiring|recruitment|campus)\s+(?:by|from|of|at)\s+([A-Z][\w&.'-]*(?:\s+[A-Z&][\w&.'-]*){0,3})/);
    if (m) company = m[1];
  }
  if (!company) {
    const dom = (raw.match(/@([a-z0-9-]+)\.[a-z.]+/gi) || []).map((d) => d.slice(1).split('.')[0]).find((d) => !FREE_MAIL.test(d));
    if (dom) company = dom.charAt(0).toUpperCase() + dom.slice(1);
  }
  if (company) result.company = trimTo(company.replace(/[.,;:]+$/, ''), 100);

  // title: the subject; without one, "Placement drive: Company", else the start of the first line
  const title = subject || (result.company ? `Placement drive: ${result.company}` : (lines.find((l) => l.length > 3) || '').slice(0, 80));
  if (title) result.title = trimTo(title, 150);

  // role
  let role = afterLabel(lines, ['role', 'position', 'designation', 'job title', 'job role', 'post', 'profile', 'opening']);
  if (!role) {
    const m = body.match(/(?:hiring|recruiting|openings?|vacanc(?:y|ies))\s+(?:for|of)\s+(?:the\s+)?(?:position|role|post)?\s*(?:of\s+)?([A-Z][\w+#./ -]{2,50}?)(?=[.,;\n(]|\s+(?:at|in|for|with|from)\b)/)
      || body.match(/(?:position|role|post)\s+of\s+([A-Z][\w+#./ -]{2,50}?)(?=[.,;\n(]|\s+(?:at|in|for|with|from)\b)/);
    if (m) role = m[1];
  }
  if (role) result.roleTitle = trimTo(role.replace(/[.,;:]+$/, ''), 100);

  // eligibility
  const elig = afterLabel(lines, ['eligibility(?: criteria)?', 'criteria', 'qualifications?', 'who can apply', 'eligible (?:students|candidates)', 'education']);
  if (elig) result.eligibility = trimTo(elig, 500);

  // dates: read the words right before each date
  const LAST = /(last date|apply (?:by|before|till|until)|deadline|register (?:by|before)|registration (?:closes|ends|last)|closing date|submit(?:ted)? (?:by|before))/i;
  const DRIVE = /(drive date|date of (?:the )?drive|drive (?:on|is on|will be)|interview date|test date|(?:test|interview|drive|session|process|walk-?in)[^.]{0,40}?(?:held|scheduled|conducted|on)\b|walk-?in|date and time|^date\s*:)/i;
  for (const u of units) {
    if (!result.lastDate && LAST.test(u)) result.lastDate = dateAfter(u, LAST) || undefined;
  }
  for (const u of units) {
    if (!result.driveDate && !LAST.test(u) && DRIVE.test(u)) result.driveDate = dateAfter(u, DRIVE) || undefined;
  }
  if (!result.driveDate) {
    const fallback = units.filter((u) => !LAST.test(u)).map((u) => findDate(u, year)).find(Boolean);
    if (fallback && fallback !== result.lastDate) result.driveDate = fallback;
  }
  if (!result.lastDate) delete result.lastDate;
  if (!result.driveDate) delete result.driveDate;

  // link: prefer one near "apply", "register" or "form"
  const urls = [...body.matchAll(/https?:\/\/[^\s<>"')\]]+/gi)].map((m) => m[0].replace(/[.,;:]+$/, ''));
  if (urls.length) {
    const near = lines.find((l) => /(apply|regist|form|link)/i.test(l) && /https?:\/\//i.test(l));
    const pick = near ? near.match(/https?:\/\/[^\s<>"')\]]+/i)[0].replace(/[.,;:]+$/, '') : urls[0];
    result.applyLink = trimTo(pick, 300);
  }

  // batch
  const batch = afterLabel(lines, ['batch', 'graduating batch', 'passout year', 'pass-?out batch']);
  if (batch && batch.length <= 40) result.targetBatch = batch;

  // details: the whole message without the mail header lines
  result.details = trimTo(body, 4000);

  const wanted = [['title', 'Title'], ['company', 'Company'], ['roleTitle', 'Role'], ['eligibility', 'Who can apply'],
    ['driveDate', 'Drive date'], ['lastDate', 'Apply by'], ['applyLink', 'Link']];
  return {
    fields: result,
    found: wanted.filter(([k]) => result[k]).map(([, l]) => l),
    missing: wanted.filter(([k]) => !result[k]).map(([, l]) => l),
  };
}
