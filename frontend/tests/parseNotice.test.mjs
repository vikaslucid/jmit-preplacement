// Run with: node tests/parseNotice.test.mjs   (no test framework needed)
import assert from 'node:assert/strict';
import { parseNotice, findDate } from '../src/components/parseNotice.js';

const today = new Date('2026-11-16');
const labelled = parseNotice(`Subject: Campus Drive - Acme Tech
Company: Acme Tech Pvt Ltd
Role: Junior Java Developer
Eligibility: BCA 2025 batch, 60% throughout
Drive Date: 12/12/2026
Last date to apply: 5th December 2026
Register here: https://acmetech.com/apply`, today).fields;
assert.equal(labelled.company, 'Acme Tech Pvt Ltd');
assert.equal(labelled.roleTitle, 'Junior Java Developer');
assert.equal(labelled.driveDate, '2026-12-12');
assert.equal(labelled.lastDate, '2026-12-05');
assert.equal(labelled.applyLink, 'https://acmetech.com/apply');

const prose = parseNotice('Infosys is hiring fresh graduates for the position of Systems Engineer. Apply by Dec 3, 2026 at https://forms.gle/x . The test will be held on 10 December 2026.', today).fields;
assert.equal(prose.company, 'Infosys');
assert.equal(prose.lastDate, '2026-12-03');
assert.equal(prose.driveDate, '2026-12-10');

assert.equal(findDate('31/02/2026'), null);                 // impossible dates are ignored
assert.equal(findDate('1.1.26'), '2026-01-01');             // day first, two-digit year
assert.deepEqual(parseNotice('', today).fields, {});         // empty input gives nothing
console.log('parseNotice: all checks passed');
