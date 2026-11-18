# Deployment guide

## What you need
A small Linux server (1 GB RAM is enough for 500 students), Java 17, a MySQL 8 database, and a domain name with HTTPS (Caddy or nginx in front gives free certificates).

## Build
```
cd frontend && npm ci && npm run build
rm -rf ../backend/src/main/resources/static && cp -r dist ../backend/src/main/resources/static
cd ../backend && mvn -DskipTests package      # target/preplacement-api-*.jar serves both API and website
```

## Run with the `prod` profile
Set these environment variables, then `java -jar preplacement-api-*.jar --spring.profiles.active=prod`.

| Variable | Meaning |
|---|---|
| DB_URL | `jdbc:mysql://host:3306/preplacement?createDatabaseIfNotExist=true` |
| DB_USER, DB_PASSWORD | database login |
| JWT_SECRET | random string, at least 32 characters (app refuses to start otherwise) |
| CORS_ORIGINS | the public address, e.g. `https://preplace.jmit.example` |
| ALLOWED_EMAIL_DOMAINS | e.g. `jmit.ac.in` (empty allows any email) |
| FACULTY_NAME, FACULTY_EMAIL, FACULTY_PASSWORD | creates the first account, who becomes HOD. Remove after first start |
| QUIZ_REVEAL_SCORED | `ALL` (default) or `HIDE_KEY`. HIDE_KEY marks right/wrong after a scored test without showing the answer, so the key cannot be copied. Chapter practice always shows answers |
| MAIL_HOST, MAIL_PORT, MAIL_USER, MAIL_PASSWORD, MAIL_FROM, PUBLIC_URL | optional. Enables emailed password-reset links |

## Docker (simplest on a server)
```
cp .env.example .env      # fill in DB_PASSWORD, DB_ROOT_PASSWORD, JWT_SECRET, PUBLIC_URL, FACULTY_*
docker compose up -d --build
```
Open `http://server:8080`. Put Caddy or nginx in front for HTTPS. Data lives in the `dbdata` volume; back it up (see below).

## Email (password-reset links)
Set MAIL_HOST, MAIL_PORT, MAIL_USER, MAIL_PASSWORD, MAIL_FROM and PUBLIC_URL. Gmail example: host `smtp.gmail.com`, port 587, your address as user, and an App Password (needs 2-step verification) as the password. A school Google Workspace or a service such as Brevo or Amazon SES also works. Test it with "Forgot password" on your own account.

### Setup with Brevo (no Gmail or app password needed)
Use this when the college has disabled Google App Passwords.
1. Sign up free at brevo.com with your college address.
2. Senders, Domains & Dedicated IPs, then Senders, then Add a sender (`JMIT Pre-Placement`, your college address). Click the verification link Brevo emails you.
3. SMTP & API, then SMTP tab, then Generate a new SMTP key.
4. Settings: `MAIL_HOST=smtp-relay.brevo.com`, `MAIL_PORT=587`, `MAIL_USER=<login shown by Brevo>`, `MAIL_PASSWORD=<the SMTP key>`, `MAIL_FROM=JMIT Pre-Placement <your college address>`, `PUBLIC_URL=<your site address>`.
5. Limits: the free plan allows 300 emails a day. Because the college's own mail settings do not list Brevo, some reset emails may land in spam or be rejected. For reliable delivery ask college IT to add Brevo's DNS record. Until then mentors can reset a password from the app.
6. Keep the SMTP key only in the server `.env`. Never put it in chat, Git or screenshots.

### Setup for Google Workspace (jmit.ac.in)
1. Best: ask the college's Google admin to create a sending account such as `preplacement@jmit.ac.in` (a normal user, not an alias). Using a dedicated account keeps your own mailbox out of it.
2. Sign in as that account, turn on **2-Step Verification** (myaccount.google.com, Security).
3. Open myaccount.google.com/apppasswords, create an app password named "JMIT app", copy the 16 letters. If the page is missing, the admin has disabled app passwords; ask them to allow it.
4. Settings: `MAIL_HOST=smtp.gmail.com`, `MAIL_PORT=587`, `MAIL_USER=preplacement@jmit.ac.in`, `MAIL_PASSWORD=<the 16 letters>`, `MAIL_FROM=preplacement@jmit.ac.in`, `PUBLIC_URL=<your site address>`.
5. Limits: Google allows about 2,000 emails a day per Workspace user, far more than this app sends. Reset emails may land in spam at first; ask students to mark them "not spam".

## WhatsApp reminders
Uses Meta's WhatsApp Cloud API. You need: a Meta Business account, a WhatsApp Business phone number, and an approved *message template* with one body variable, for example: "Hi {{1}}, your mentor has asked you to continue your placement practice today. Open the JMIT Pre-Placement app and try one quiz." Then set WHATSAPP_TOKEN (a permanent system-user token), WHATSAPP_PHONE_NUMBER_ID and WHATSAPP_TEMPLATE. Meta charges per conversation and approves templates by hand, so allow a few days. Students are messaged only if they added a number and ticked the opt-in box.

## Operations
- **Backups:** run `./tools/install-backup.sh` once on the server. It schedules a nightly backup (02:30, newest 14 kept in `~/backups`) and takes one immediately. Restore with `./tools/restore.sh ~/backups/<file>`. Copy `~/backups` to your laptop now and then (the VM disk is not a safe second copy).
- **Monitoring:** point UptimeRobot (free) at `https://your-address/api/health`.
- **Updates:** replace the jar and restart. Tables upgrade themselves (`ddl-auto=update`). Take a backup first.
- **Security:** keep the server patched, never commit secrets, change the seeded password after first login.

## After you deploy: run the smoke test
From any computer with Python 3 (no installs needed):

```
python3 tools/smoke_test.py https://your-site.example --email you@jmit.ac.in
```
It registers a throw-away student, takes a quiz, checks permissions, asks the app to send a reset email to the address you give, and deletes the student again. Because every signup now needs approval, set `SMOKE_ADMIN_EMAIL` and `SMOKE_ADMIN_PASSWORD` as environment variables: the Admin approves the test student, and the script also checks that the default practice password no longer works. Every line says PASS or FAIL.
