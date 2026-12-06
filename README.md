# JMIT Pre-Placement Program

A web application that helps JMIT BCA students prepare for placements and lets faculty see how each student and the whole batch are doing.

* **Students:** log in to an account their mentor created, take topic quizzes (technical and non-technical), read handout notes, build interview answers, and track a placement-readiness score.
* **Faculty:** see every student's latest scores, how many are interview-ready, and which topics are weakest.
* **Ready for videos:** the structure leaves room for short video lessons beside each topic.

Stack: **React 18 (Vite)** front end, **Spring Boot 3 (Java 17)** REST API, **Spring Security + JWT**, **Spring Data JPA**, **H2** for development and **MySQL** for production.

---

## 1. Architecture

```
 Phone or laptop browser
┌─────────────────────────────┐
│  React single-page app      │   one origin, one deployment
│  login · dashboard · quiz   │ ┌──────────────────────────────────────────────┐
│  interview · faculty cohort │ │ Spring Boot application (one jar)            │
└──────────────┬──────────────┘ │                                              │
               │  GET /  ───────┼─► static files (the built React app)         │
               │                │                                              │
               │  /api/...  ────┼─► web → security → service → repository ──┐  │
               │  JSON + Bearer │                                           │  │
               │  token         └───────────────────────────────────────────┼──┘
               │                                                            ▼
               │                                                   ┌────────────────┐
               │                                                   │ H2 (dev)       │
               │                                                   │ MySQL (prod)   │
               │                                                   └────────────────┘
```

**One deployable.** The React app is built into plain files and placed inside the Spring Boot jar. Starting the jar serves both the screens and the API from the same address. That means no CORS configuration, one thing to host, and one link to share. During development the two run separately and Vite forwards `/api` calls to port 8080.

**Front-end structure.** `api.js` is the only file that calls the server. `auth.jsx` holds who is logged in. `App.jsx` decides which screens exist and who may open them. Each file in `pages/` is one screen and uses `components/ui.jsx` for shared pieces.

**Request flow for "finish a quiz"**
1. `Quiz.jsx` collects the chosen options in memory and calls `api.submit`.
2. `api.js` sends `POST /api/topics/{id}/attempts` with the token in the `Authorization` header.
3. `JwtAuthFilter` verifies the token and loads the user.
4. `TopicController` passes the answers to `QuizService`, which checks every answer, counts the score against the stored answer key, and saves the attempt.
5. The response contains the score, the correct answers and explanations. `Quiz.jsx` shows them.

**Design decisions worth explaining in an interview**

| Decision | Reason |
|---|---|
| Grading happens on the server | The browser never receives the answer key before submitting. A student cannot find answers in the network tab |
| Token holds only the user id; role is read from the database on each request | Demoting or deleting a user takes effect immediately |
| React build is served by Spring Boot | One deployment, no CORS, simple hosting |
| `HashRouter` (addresses look like `/#/practice`) | The server needs no special rules for opening a screen directly |
| Scoring weights and cut-offs are configuration | Faculty can change 60/40 and 40/70 without code changes |
| Per-field validation messages from the API are shown next to the form fields | Users see exactly what to fix |

**Readiness score.** For each track, average the student's latest quiz percentage on every topic (topics not tried count as 0). Readiness = 0.6 x technical + 0.4 x non-technical. Below 40 is "Getting started", 40 to 69 is "Building", 70 and above is "Interview-ready".

---

## 2. Running it

**Needs:** Java 17+, Maven 3.9+, Node 18+ (Node 20 recommended).

**A. Everything as one app (simplest)**

```bash
./build.sh                                   # builds React, bundles it, builds the jar (runs all tests)
java -jar backend/target/preplacement-api-0.1.0.jar
# open http://localhost:8080
```

Development login for faculty: `faculty@jmit.local` / `ChangeMe-Dev-123` (dev profile only). Students cannot register (from v9.4): a mentor, the HOD or the Admin creates each student account.

**B. Developing with live reload**

```bash
cd backend  && mvn spring-boot:run           # API on :8080
cd frontend && npm install && npm run dev    # app on :5173, forwards /api to :8080
```

**C. Production (Docker)**

```bash
docker build -t jmit-preplacement .
docker run -p 8080:8080 \
  -e DB_URL=jdbc:mysql://HOST:3306/preplacement -e DB_USER=... -e DB_PASSWORD=... \
  -e JWT_SECRET=<random 32+ characters> -e CORS_ORIGINS=https://your-site \
  -e ALLOWED_EMAIL_DOMAINS=your-college-domain \
  -e FACULTY_EMAIL=... -e FACULTY_PASSWORD=... \
  jmit-preplacement
```

Hosting platforms that provide a `PORT` variable are supported. See `backend/README.md` for every setting.

---

## 3. Every file, explained

### Project root

| File | Purpose |
|---|---|
| `README.md` | This document |
| `build.sh` | One command that builds the React app, copies it into the Spring Boot project, and builds the jar |
| `Dockerfile` | Three-stage build: React app, then the jar with the React build inside it, then a small Java runtime image. Not built in the environment where this was written, so try it once before relying on it |
| `.dockerignore` | Keeps `node_modules`, build output and local data out of the Docker build |
| `.gitignore` | Keeps build output, dependencies, local databases and secrets out of Git |

### `frontend/` (React)

| File | Purpose |
|---|---|
| `package.json` | Lists the libraries (React, React Router, Vite) and the commands `npm run dev` and `npm run build` |
| `package-lock.json` | Exact versions installed, so every machine gets the same ones |
| `vite.config.js` | Build tool settings. In development it forwards `/api` requests to the Spring Boot API |
| `index.html` | The single page the app loads into. Sets the phone-friendly viewport, fonts and the icon |
| `src/main.jsx` | Starts React and wraps the app in the router and the login state |
| `src/App.jsx` | The map of screens. `Protected` blocks users who are not logged in or have the wrong role. `Shell` draws the header and the role-specific menu |
| `src/api.js` | Every server call in one place. Adds the token, turns error responses into readable messages, and signals when a token has expired |
| `src/auth.jsx` | Login state for the whole app: restores a saved session on load, provides `login` and `logout` |
| `src/styles.css` | All styling: colours, spacing, phone-first layout, dark mode |
| `src/components/ui.jsx` | Shared pieces: `useFetch` (load data with loading and error states), `Async`, progress `Bar`, readiness `Ring`, status `BandPill`, `Percent` |
| `src/pages/Login.jsx` | Login and student registration in one screen, with field-level errors |
| `src/pages/Dashboard.jsx` | Student home: readiness ring, technical and non-technical progress, weakest topic shortcut, recent attempts |
| `src/pages/Practice.jsx` | Topic cards grouped by track, with a quiz button and handout notes that load when opened |
| `src/pages/Quiz.jsx` | One question at a time, answers kept in memory, server-graded result with explanations |
| `src/pages/Interview.jsx` | STAR answer builder (with a speaking-time estimate) and common interview questions |
| `src/pages/Lessons.jsx` | Planned video lesson list and a player that plays a video file from the user's own device |
| `src/pages/Cohort.jsx` | Faculty view: band counts, weakest topics, student table with batch, status and sort filters |

### `backend/` (Spring Boot)

Fully described in `backend/README.md`, including every Java file, the settings files, the seed data and the tests. In short:

| Folder | Contents |
|---|---|
| `src/main/java/.../config` | Typed settings, security rules, wiring |
| `src/main/java/.../security` | JWT creation and checking, the request filter |
| `src/main/java/.../domain` | Tables as Java classes: users, topics, questions, attempts |
| `src/main/java/.../repository` | Database queries |
| `src/main/java/.../service` | Grading, scoring and cohort rules |
| `src/main/java/.../web` | The REST endpoints and error handling |
| `src/main/java/.../seed` | Loads the 18 topics and 1,194 questions at startup |
| `src/main/resources` | Settings per environment and `seed/topics.json` (all quiz content) |
| `src/test` | 24 automated tests |

---

## 4. What has been tested

* 24 backend tests pass (`mvn test`, also run by `build.sh`).
* The finished jar, with the React app inside, was run and driven in a real headless Chrome at phone size (390 x 844): wrong login, weak password, registration, handout notes, a full quiz with server grading, the dashboard update, the STAR builder, logout, faculty login, the cohort view with filtering, role redirects, and a page reload keeping the session.
* **Not tested:** a real MySQL server (H2 stood in), the `Dockerfile`, and use on real phones and browsers other than Chrome.
* The front end has no automated tests yet. Adding component tests (Vitest and Testing Library) is a good next step.

## 5. Known gaps before real students use it

1. **HTTPS is required.** Host behind TLS so passwords and tokens never travel in plain text.
2. **No login attempt limits yet,** so passwords can be guessed repeatedly.
3. **No password reset or email verification.** A faculty-side reset is the stop-gap.
4. **Token is kept in the browser's local storage.** This is common and simple, but a script-injection flaw could read it. The app has no user-written HTML, which lowers the risk. A later version can move to secure cookies.
5. **Quiz questions** were written by an AI assistant and must be reviewed by subject faculty.
6. **Student data** (names, emails, scores) needs an agreed owner, access rule and retention period at the institute.
7. **Faculty management:** one seeded faculty account, and no screens to add faculty or edit questions yet.
8. **Videos:** the Lessons screen is a placeholder. Real upload and storage is a separate feature.

## 6. Next steps (see the version sections below for what has since been added)

Faculty question management, then video lessons, then rate limiting and password reset.


## Levels, sections and the question banks (added in version 2)

**What it is.** Every topic now has levels (Beginner, Intermediate, Advanced) and chapter-style sections.

| Topic | Track | Sections | Questions |
|---|---|---|---|
| C Programming | Technical | 15 | 135 |
| Python | Technical | 12 | 108 |
| Java | Technical | 11 | 99 |
| SQL | Technical | 11 | 99 |
| Web Development | Technical | 9 | 81 |
| Backend | Technical | 9 | 81 |
| Data Structures in C | Technical | 6 | 54 |
| Communication, Interpersonal, Workplace Soft Skills, Interview Prep | Non-technical | 6 each | 54 each |
| Aptitude & Reasoning | Non-technical | 6 | 54 |
| AI, ML & Deep Learning | Technical (shared by all departments) | 6 | 57 |
| GATE CSE | Exam preparation | 10 | 60 |
| Quantitative Aptitude (Exams) | Exam preparation | 7 | 42 |
| English for Competitive Exams | Exam preparation | 6 | 36 |
| General Awareness | Exam preparation | 6 | 36 |
| Banking & Financial Awareness | Exam preparation | 6 | 36 |
| **Total (18 topics)** | | | **1,194** |

All questions are original; no textbook or website text was copied. Questions that show code
(about 500 "what is the output?" questions in C, Python, Java, JavaScript and SQL, plus the arithmetic questions of Aptitude, which are recomputed in Python) were checked by actually running
the code with `tools/question-bank/build.py`. Concept and soft-skill questions cannot be run, so they need teacher review.
The sections follow the topics that placement tests (TCS, Infosys, Wipro and similar) commonly cover.

**Three kinds of quiz** (`QuizService`):
| Kind | How to start | Questions | Counts toward score? |
|---|---|---|---|
| Level test | `/quiz/{id}?level=BEGINNER` | random 15 (or all, if the level has fewer) from that level | Yes |
| Chapter practice | `?section=Pointers` (optional `&level=`) | the chapter's 9 (or 3) questions | No |
| Whole topic | no parameters, only for a topic without levels | all questions | Yes |

**Scoring** (`TopicScoring`, pure and unit-testable): a topic with levels scores
Beginner 20% + Intermediate 30% + Advanced 50% of the latest result at each level; a level not yet tried counts 0.
Readiness is unchanged: 0.6 technical + 0.4 non-technical.

**Files changed or added**
- `domain/Difficulty.java` (new): the three levels and their weights.
- `domain/Question.java`: new `key`, `difficulty`, `section`, `code` fields. `key` (like `c-pointers-i2`) lets the seeder add questions without duplicating.
- `domain/Attempt.java`: new `difficulty`, `section`, `scored` fields.
- `service/TopicScoring.java` (new): turns the latest scored attempts into a topic percent.
- `service/QuizService.java`: level tests, chapter practice, validation (a level test needs at least 10 answers or the whole level, and every submitted question must belong to the chosen level or section, so nobody can submit one easy question for 100%).
- `repository/AttemptRepository.java`: queries for the latest scored attempt per (topic, level).
- `seed/DataSeeder.java`: adds missing keyed questions on every start; old keyless questions of a topic are replaced, so existing databases upgrade by themselves.
- `seed/topics.json`: all 495 questions (generated by `tools/question-bank`).
- Frontend: new `pages/TopicPage.jsx` (levels and chapter list), `Quiz.jsx` (code blocks, level/section, practice label), `Practice.jsx`, `api.js`, `styles.css`.
- `tools/question-bank/` (new): the question sources and the checker described above.

**Known limits.** Questions were written by an AI assistant and need review by subject faculty.
A student can read the answers in the review after finishing a quiz (this is practice, not an exam).
Old whole-topic attempts from version 1 still count until the student takes a level test.


## Faculty question management (added in version 3)

Faculty can add, edit and remove quiz questions from the **Questions** tab, with no code change or redeploy.

**How it works**
- Endpoints (faculty only, protected by the existing `/api/faculty/**` rule): `GET/POST /api/faculty/questions`, `PUT/DELETE /api/faculty/questions/{id}`.
- Students see changes at once, because quizzes read from the database.
- "Remove" hides a question (`active = false`) and does not delete the row. Reason: the seeder adds seed questions by key on every start, so a real delete would bring a removed seed question back.
- Questions added by faculty get a `custom-...` key, which keeps them safe from the seeder's clean-up of old keyless questions.
- Server-side checks: 2 to 6 distinct non-empty options, the correct answer must be one of them, and a topic that uses levels needs a level and a section on every question.

**Files**
- `service/QuestionManageService.java` (new): the rules above.
- `web/QuestionManageController.java` (new): the four endpoints.
- `dto/ManageDtos.java` (new): `QuestionInput` (what faculty send) and `QuestionAdminView` (includes the answer).
- `domain/Question.java`: new `active` flag. `repository/QuestionRepository.java`: `findActiveByTopic`; `QuizService` now reads only active questions.
- Frontend: `pages/Manage.jsx` (topic, section and level filters, list, add/edit form), `api.js`, `App.jsx` (route and menu).
- Tests: 3 new integration tests (students blocked, add/edit/remove visible to students, invalid input rejected). 37 tests in total.

**Limits.** Edits made in the screen are stored in the database only, not in `seed/topics.json`. Back up the `data` folder (or the MySQL database). Faculty cannot yet add a new topic or restore a removed question.


## Video lessons from YouTube (added in version 4)

Videos are **YouTube links, not uploaded files**. The app stores only the YouTube id, so it needs no video storage and works with any channel (for example Gate Smashers).

**How it works**
- Faculty open **Video lessons**, pick a topic, paste any YouTube link (watch, youtu.be, shorts, embed, or a playlist) and give it a title and an optional note.
- The server (`YouTubeLinks`) reads the link, keeps only the id and whether it is a single video or a playlist, and refuses anything that is not YouTube. Students then watch it inside the app in a privacy-enhanced player (`youtube-nocookie.com`).
- A playlist link is embedded as one playlist player (the student picks lectures inside it). The app does not copy a playlist's individual videos, because that would need a YouTube API key.
- Students see the videos on the **Video lessons** page (grouped by topic) and on each topic's page. Faculty can remove a video (this one is a real delete, because no seeder re-creates videos).

**Files**
- `domain/Video.java` (new): the `videos` table: topic, kind (VIDEO or PLAYLIST), YouTube id, title, note.
- `repository/VideoRepository.java` (new): queries by topic, in the order they were added.
- `service/YouTubeLinks.java` (new): link parsing and validation, and the embed and watch addresses.
- `service/VideoService.java` (new): list, add (rejects duplicates per topic), remove.
- `dto/VideoDtos.java` (new): `VideoInput` (what faculty send) and `VideoView` (what everyone gets).
- `web/VideoController.java` (new): `GET /api/videos`, `GET /api/topics/{id}/videos` (any logged-in user); `POST` and `DELETE /api/faculty/videos` (faculty only, by the existing `/api/faculty/**` rule).
- Frontend: `components/Videos.jsx` (player card, topic block, add form, library), `pages/Lessons.jsx` (now real), `pages/TopicPage.jsx` (shows the topic's videos), `api.js`, `styles.css` (16:9 player).
- Tests: 3 new integration tests (students cannot add, link formats and duplicates, non-YouTube links rejected). 40 tests in total.

**Limits.** Videos need an internet connection and can vanish if the channel owner removes them. YouTube shows its own suggestions at the end of a video. No watch tracking yet. Choose videos you have watched yourself; the app does not check their content.

**Starter lessons (added in version 4.1).** `backend/src/main/resources/seed/videos.json` lists starter videos, and `DataSeeder.seedVideos()` adds them on the first start, only while the videos table is empty. Two Gate Smashers playlists are included: Programming in C (for C Programming) and DBMS (for SQL & DBMS). To add more, either use the Video lessons screen, or add entries to `videos.json` for a fresh database. Tests: 41 in total.


## Mentors, mentees and the head of department (added in version 5)

**Roles.** Student, Mentor and HOD.
- A **mentor** sees and manages only their own mentees. They add a mentee by email: an existing student is linked, and a new student gets an account with a temporary password shown once. They can also stop mentoring a student (the student keeps their account and scores). Mentors also manage questions and videos.
- The **HOD** can do everything a mentor does with their own mentees, and also sees the whole department, creates mentor accounts, and assigns or moves students between mentors (**Department** tab). Mentors cannot see each other's mentees.
- Each student has at most one mentor, so groups never overlap. A mentor cannot take a student who already has another mentor (the HOD moves them).
- Everyone can change their own password (click your name at the top).

**Design decision: the HOD is a flag, not a new stored role.** The `users.role` column only ever holds STUDENT or FACULTY. The HOD is a FACULTY row with `is_head = true`, and `User.effectiveRole()` reports HOD. Reason: a database created by an earlier version restricts the role column to the old values, and `ddl-auto=update` cannot widen that restriction, so storing a new value would crash the upgrade. This was found by testing an upgrade from the old jar. On startup, if no HOD exists, the seeded first account (`app.seed.faculty-*`) is promoted to HOD.

**Files**
- `domain/User.java`: new `mentor` (many students to one mentor) and `head` fields, `effectiveRole()`. `domain/Role.java`: STUDENT, FACULTY (shown as "Mentor"), HOD.
- `service/MentorService.java` (new): all mentor and HOD rules (my cohort, add and remove mentee, department cohort, mentor summaries, create mentor, assign).
- `service/AuthService.java`: `createUser` (shared by registration, mentors and the HOD), `temporaryPassword`, `changePassword`.
- `service/CohortService.java`: now takes the group of students to report on, instead of always using everyone.
- `web/FacultyController.java` (mentor endpoints, own mentees only): `GET /api/faculty/cohort`, `POST /api/faculty/mentees`, `DELETE /api/faculty/mentees/{id}`.
- `web/HodController.java` (new, HOD only): `GET/POST /api/hod/mentors`, `GET /api/hod/cohort?mentorId=&unassigned=`, `PUT /api/hod/students/{id}/mentor`.
- `web/AuthController.java`: `PUT /api/auth/password`. `config/SecurityConfig.java`: `/api/hod/**` for HOD, `/api/faculty/**` for mentors and HOD. `security/JwtAuthFilter.java`: the HOD also holds the mentor authority.
- `dto/MentorDtos.java` (new), `CohortDtos` (adds mentor to each student row), `AuthDtos` (mentor name, password change).
- Frontend: `pages/Cohort.jsx` (My mentees with the Add mentee form, or the Department view with mentor filter and assign menu), `pages/Hod.jsx` (new), `pages/Account.jsx` (new), `components/TempPassword.jsx` (new), `App.jsx` (roles and tabs), `api.js`.
- Tests: 5 new integration tests (own-mentees-only visibility, creating a student with a temporary password, mentors blocked from HOD endpoints, HOD department and assignment, password change). 46 tests in total.

**Limits.** Temporary passwords are shown once on screen and must be passed on by the mentor; there is no email sending or forgotten-password reset yet. Only the HOD can move a student between mentors. Mentors cannot be removed or demoted from the screen yet, and there is no screen to name a second HOD.


## Activity tracking: time spent and last login (added in version 6)

Every account stores how much time the person has spent in the app, when they last logged in, when they were last active, and how many times they have logged in. Mentors see these for their mentees (My mentees table), and the HOD sees them for every mentor (Department, Mentors table) and every student. Everyone sees their own numbers on the **Account** page (click your name at the top).

**How time is counted**
- The open app sends one small "ping" a minute (`useActivity.js`), but only while the page is visible and the person has touched it in the last 3 minutes, so a tab left open overnight does not count.
- The **server** does the arithmetic (`ActivityService.ping`): each ping adds the time since the previous ping, but only if that gap is 90 seconds or less. A longer gap means the app was closed, so nothing is added; out-of-order pings add nothing. Because the server's clock is used, a browser cannot invent hours, and two open tabs do not count twice.
- Logging in or registering sets the last login time and adds one to the login count.
- Precision is about a minute. It measures time the app was on screen and in use, not time spent studying offline.

**Files**
- `domain/User.java`: new columns `last_login_at`, `last_active_at`, `login_count`, `active_seconds` (added to an existing database automatically; existing accounts start at zero).
- `service/ActivityService.java` (new): the counting rules above. `web/ActivityController.java` (new): `POST /api/me/ping` and `GET /api/me/activity`, for any signed-in person.
- `service/AuthService.java`: records the login. `dto/ActivityDtos.java` (new), plus new fields in `CohortDtos.StudentRow` and `MentorDtos.MentorSummary`.
- Frontend: `useActivity.js` (new, the minute-by-minute report, started in `App.jsx`), `components/format.js` (new, "2 h 5 min" and "Today 10:30"), `pages/Account.jsx` (your activity), `pages/Cohort.jsx` and `pages/Hod.jsx` (new columns).
- Tests: 3 new integration tests (counting rules with short and long gaps, login counting and the ping needing a login, mentor and HOD visibility). 49 tests in total.

**Privacy.** Tell students that their mentor and the HOD can see these numbers; the Account page says so. **Limits.** There is no per-day history or chart yet, only totals and the latest times.

## Trust and security (added in version 7)

**Architecture addition.** Every sensitive action now passes through three small services: `LoginAttemptService` (stops password guessing), `AuditService` (writes an append-only record of who changed what) and `Mailer` (sends email, or only logs when mail is not set up). Controllers stay thin; `AuthService`, `MentorService`, `PasswordResetService` and `UserDataService` hold the rules. The React app gained public pages (`/#/forgot`, `/#/reset`, `/#/privacy`) outside the login wall.

**Backend files (`backend/src/main/java/com/jmit/preplacement/`)**

| File | Purpose |
|---|---|
| `service/LoginAttemptService.java` | In memory. Five wrong passwords for an email lock it for 15 minutes (HTTP 429). Unknown emails are counted too, so attackers learn nothing. Cleared on success. |
| `domain/AuditEvent.java`, `repository/AuditEventRepository.java`, `service/AuditService.java` | The audit table and the one method (`record`) other services call. The actor is read from the logged-in user. Rows are never updated or deleted. |
| `service/Mailer.java`, `config/MailConfig.java` | Interface plus a choice at startup: real SMTP when `MAIL_HOST` and `MAIL_FROM` are set, otherwise a log-only version. The app works either way. |
| `domain/PasswordReset.java`, `repository/PasswordResetRepository.java`, `service/PasswordResetService.java` | Reset tokens: 32 random bytes, only the SHA-256 hash is stored, valid 30 minutes, single use, three requests per hour per user. The "forgot" endpoint always answers 204 so emails cannot be probed. |
| `service/UserDataService.java`, `web/AccountController.java` | Consent (`POST /api/me/consent`) and data export (`GET /api/me/export`). There is no student self-delete (`DELETE /api/me` was removed). Accounts are deleted only by the Admin, the HOD or the student's own mentor, and every removal is audited. When a new table references students, add it to `deleteStudent`. |
| `web/AuthController.java`, `service/AuthService.java` | Added `/forgot`, `/reset`, `/refresh`; registration now needs consent; login does lockout and audit. |
| `service/MentorService.java`, `FacultyController`, `HodController` | Staff password reset (mentor for own mentees, HOD for anyone but self) shows a temporary password once; audit endpoint `GET /api/hod/audit`; HOD delete. |
| `domain/User.java` | New `consentAt`. Old databases get a safe default, so upgrades work in place (tested). |

**Frontend files (`frontend/src/`)**

| File | Purpose |
|---|---|
| `pages/Forgot.jsx`, `pages/Reset.jsx` | The two steps of password reset. |
| `pages/Privacy.jsx` | The privacy notice. The department should edit the wording and add a contact email. |
| `pages/Audit.jsx` | HOD-only table of changes with a filter and paging. |
| `pages/Login.jsx` | Consent checkbox on registration, "Forgot your password?" link. |
| `pages/Account.jsx` | "Download my data" (students cannot delete their own account). |
| `pages/Cohort.jsx`, `pages/Hod.jsx`, `components/TempPassword.jsx` | Reset-password buttons, HOD delete, reusable one-time password box. |
| `App.jsx`, `useActivity.js`, `api.js`, `auth.jsx` | New routes, a consent screen for students who registered before v7, a session refresh about every 45 minutes while active. |

**Operations files:** `.github/workflows/ci.yml` (tests and build on every push), `DEPLOYMENT.md` (MySQL settings, backups, monitoring), `run-pkg/.../backup-windows.bat` (copies the `data` folder with a timestamp), `tools/loadtest/load_test.py` (the load test below).

**Tested.** 58 automated tests pass. In a real browser: register needs consent, export downloads, delete works, forgot-password and the audit page load. The app was started with the `prod` profile on a real MariaDB (MySQL-compatible) and logged in. A database made by the previous version opens with the new one (the old faculty account becomes HOD, the old student is asked for consent).

**Load test, honestly.** 500 students registered, logged in, took three quizzes each and viewed their activity, with 50 at once and the HOD refreshing the department view throughout: 0 errors, 74 s in total. Typical requests took 0.3 to 0.4 s; login and register about 1 s because password hashing is deliberately slow. The 95th percentile was 1 to 2.4 s. This ran on a shared sandbox machine with the database on the same box, so a real server should do at least as well, but it is not a promise.

**Not done yet / needs you:** email only works once SMTP details are supplied; WhatsApp reminders need a paid service; the Docker image is still unrun because the sandbox has no Docker daemon.

## Email, WhatsApp reminders and Docker (added in version 7.1)

**Architecture addition.** Outgoing messages go through two small interfaces, `Mailer` and `WhatsAppSender`. Each has a real version (SMTP, Meta WhatsApp Cloud API) that is switched on only when its settings exist, and a harmless stand-in otherwise, so the app runs the same with or without them. `NudgeService` is the only code that uses both: a mentor's "Remind" button sends an email and, if the student agreed, a WhatsApp template message.

| File | Purpose |
|---|---|
| `service/WhatsAppSender.java` | The interface: send one template message, get back SENT, FAILED or NOT_CONFIGURED. |
| `service/CloudApiWhatsAppSender.java` | Calls `POST {apiBase}/{phoneNumberId}/messages` with a Bearer token and a template body (the student's name is the one variable). |
| `config/WhatsAppConfig.java` | Picks the real sender only if token, phone-number-id and template are all set. `config/AppProperties.java` gained a `WhatsApp` record. |
| `service/NudgeService.java` | Checks the student is the mentor's mentee (the HOD may remind anyone), allows one reminder per student per 12 hours, sends, and writes an audit line. |
| `dto/ContactDtos.java`, `AccountController`, `UserDataService` | `GET/PUT /api/me/contact`: a WhatsApp number (10 digits become 91 plus the number) and an opt-in box. Included in the data export; removed when the account is deleted. |
| `domain/User.java` | New columns `phone` and `whatsapp_opt_in` (default off, so old databases upgrade in place). |
| `web/FacultyController`, `web/HodController` | `POST /api/faculty/mentees/{id}/nudge`, `POST /api/hod/students/{id}/nudge`. |
| Frontend `pages/Account.jsx`, `pages/Cohort.jsx`, `api.js`, `pages/Privacy.jsx` | WhatsApp box on the Account page, "Remind" button on each student row, privacy notice updated. |
| `Dockerfile`, `.dockerignore`, `docker-compose.yml`, `.env.example` | Three-stage build, runs as a normal user, health check on `/api/health`. Compose starts the app plus MySQL 8.4 with a saved volume; secrets come from `.env`. |

**Tested.** 61 automated tests pass (3 new: reminder rules, and the request sent to WhatsApp checked against a stand-in server). Email: a real reset message was delivered to a local test mail server and the emailed link changed the password (a second use was refused). WhatsApp: the whole path ran against a stand-in for Meta's server and the right request arrived.

**Not proven here.** The Docker image was not built: the sandbox has no Docker engine (only the compose file's syntax was checked). Nothing has been sent through a real SMTP provider or through Meta, because that needs your accounts. MySQL 8.4 itself was not run; MariaDB was.

**Naming note.** The top account is shown as **Admin** on screen (a programme administrator, who is also a mentor with their own mentees). In the code and database it is still called HOD (`users.is_head`, `/api/hod/**`), so nothing had to be migrated. A real department head who only needs to look at results is supported from 8.1 as a read-only "HOD (view only)" account.

## Insight: question accuracy, notes, progress and reports (added in version 8)

**Architecture addition.** One new service, `InsightService`, answers "how is this student doing over time and what has the mentor noted". It reads two new tables (`daily_activity`, `mentor_notes`) plus the existing attempts. Access rules live in one place (`requireStudent`): a mentor reaches only their own mentees, the admin reaches everyone, students reach only their own progress and never the notes. Question statistics are updated inside `QuizService.submit` with single atomic `UPDATE` statements, so two students answering at once cannot lose each other's count.

**Backend files (`backend/src/main/java/com/jmit/preplacement/`)**

| File | Purpose |
|---|---|
| `domain/Question.java`, `repository/QuestionRepository.java`, `service/QuizService.java` | New columns `times_answered`, `times_correct`, `reviewed_at`, `reviewed_by`. Every answered question is counted when a quiz is submitted. Editing a question clears its statistics and reviewed mark, because the old numbers no longer describe it. |
| `service/QuestionManageService.java`, `web/QuestionManageController.java`, `dto/ManageDtos.java` | `PUT /api/faculty/questions/{id}/reviewed`, and accuracy fields in the question list. |
| `domain/MentorNote.java`, `repository/MentorNoteRepository.java` | A private note about a student with an optional follow-up date and a done flag. |
| `domain/DailyActivity.java`, `repository/DailyActivityRepository.java`, `service/DailyActivityWriter.java` | One row per person per day (India time) with seconds in the app. The writer runs in its own transaction so a race between two pings cannot break either. `ActivityService.ping` feeds it. |
| `service/InsightService.java`, `dto/InsightDtos.java` | Progress (last 60 quiz results and 14 days of minutes), the student detail view, notes, follow-ups due, and `inactiveDays`. |
| `service/CsvExport.java` | Builds the CSV. A cell starting with `=`, `+`, `-` or `@` gets an apostrophe in front so Excel cannot run it as a formula; cells with commas or quotes are quoted; a byte-order mark makes Excel read accents correctly. |
| `web/InsightController.java` | `GET /api/me/progress`; mentors: `/api/faculty/mentees/{id}/detail`, `/notes`, `/api/faculty/notes/{id}/done`, `/api/faculty/followups`, `/api/faculty/cohort.csv`; admin: `/api/hod/students/{id}/detail`, `/notes`, `/api/hod/cohort.csv`. Every CSV export is written to the audit log. |
| `service/CohortService.java`, `dto/CohortDtos.java` | Each student row now carries `inactiveDays`. |
| `service/UserDataService.java` | Deleting a student also deletes their notes and daily rows. |

**Frontend files (`frontend/src/`)**

| File | Purpose |
|---|---|
| `pages/StudentDetail.jsx` | The page opened by clicking a student's name: last active, time in app, 14-day chart, score history, recent quizzes, and the notes with follow-up dates. |
| `components/Charts.jsx` | Two small SVG charts, no chart library: `MinutesChart` and `ScoreHistory`. They have text labels for screen readers. |
| `pages/Cohort.jsx` | Names link to the detail page; an "Activity" filter (not active 7 or 14 days, never logged in); an "Inactive N days" badge; "Download CSV"; a "Follow-ups due" box for the mentor. |
| `pages/Manage.jsx` | Each question shows "% right, answered N times", a flag ("Hard", "Check the answer key", "Very easy"), a Reviewed badge and a button to mark or clear it; a "Show" filter (not reviewed, hard, possibly wrong) and a count of reviewed questions. |
| `pages/Account.jsx` | Students see their own score history and 14-day chart. |
| `api.js`, `App.jsx` | New calls and the `/student/:id` route. `downloadCsv` fetches with the login token and saves the file, because a plain link would not carry the token. |

**Tested.** 66 automated tests pass (5 new: statistics and reviewed mark, note permissions and follow-ups, progress and daily minutes, CSV safety and who may export, inactive days). A database made by version 7 opens with version 8 (the new columns and tables are added by themselves). In a real browser: department list, student detail page, adding and ticking off a note, CSV download, question reviewed mark. The page was also checked at phone width.

**Two bugs the tests caught, now fixed.** `day` is a reserved word in the test database, so the column is named `activity_day`. A parameter inside a counting `UPDATE` clashed with the column default, so the two counters use fixed `+1` statements.

**Limits.** (Notes in the data download were added in 8.1.) Accuracy numbers count every answer, including practice quizzes and repeats by the same student. Daily minutes start from the day v8 is installed. The inactive filter works in the browser on the list it already has, which is fine for one mentor's students.

## Hardening release (version 8.1): the known weak points

This release answers an honest review of version 8. Each item below says what was wrong, what changed, and what is still not solved.

**Architecture additions.** No new layer. Three small features sit in the existing layers: reports (`QuestionReport` entity, a student endpoint, a count in the teacher's list), handouts (a `handout` text column on `Topic`, rendered by a safe markdown component), and a view-only role (a flag on the user row, one extra rule in `SecurityConfig`). The role is a flag, not a new value in the `role` column, because databases from earlier versions restrict that column and cannot be widened by `ddl-auto=update` (the same reason the admin is a flag). The upgrade was tested: a version 8 style database with the new columns and table removed opens with this version and re-creates them.

**1. Answer leakage** (`QUIZ_REVEAL_SCORED`). Setting `HIDE_KEY` makes a scored level test show only right or wrong, with the key and explanation hidden for the questions the student missed. Chapter practice always shows answers, so students still learn. Default stays `ALL`, because a level test is a random 15 from 54 to 135 questions, so a shared key only helps a little, and seeing answers is the point of a practice tool. Choose `HIDE_KEY` if scores are used for grading. Still true: a student who copies answers from a friend's screenshot cannot be stopped.

**2. Question quality.** `tools/audit_questions.py` checks all 927 seed questions for bad answer indexes, repeated options and questions, and missing explanations: 0 errors. It also found a real problem: in the Backend and the four soft-skills topics (about 340 questions) the correct option is the longest one in about 80 percent of questions, so a student can guess by length. Not fixed: it needs the wrong options rewritten by a person who knows the subject. Also new: students can press "Report a problem with this question" after a quiz (one report per student per question), teachers see the count and can filter "Reported by students", and editing a question clears its reports. A teacher still has to confirm that each answer is right: the 500 code-output questions were verified by running the code, the rest were not.

**3. Handout notes.** Every topic now has a full handout (about 400 words each, 12 files in `backend/src/main/resources/seed/handouts/`), shown on the topic page with a "Print or save as PDF" button. Teachers edit the handout in the Questions screen ("Edit this topic's handout"). The seed only fills an empty handout, so teacher edits are never overwritten. The markdown renderer (`components/Markdown.jsx`) builds React elements and never raw HTML, so pasted text cannot run scripts. Still true: the handouts were written by an AI and need a teacher's read-through for accuracy and local examples.

**4. Scale.** `CohortScaleTest` seeds 3,000 students with 216,000 attempts. A mentor's view of 40 students took about 500 ms and now takes about 100 ms, because it reads only those students' rows. The whole-department view takes about 2 seconds at 3,000 students. Still true: that grows with the number of students (about 8 seconds at 10,000), the department table is not paged, and there is no database migration tool (Flyway). Fine for hundreds of students; plan more work beyond a few thousand.

**5. View-only HOD** (`Role.VIEWER`). The real head of department gets an account the admin creates ("Add a mentor or a view-only HOD"). They log in with the HOD button, see the department, mentors, student details and the audit log, and every change is refused by the server (not just hidden on screen). Students cannot be assigned to them.

**6. Mentor notes in the data download.** A student's "Download my data" now includes the mentor notes written about them. The privacy notice and the notes box say so, and tell mentors to write factually.

**7. Smoke test.** `tools/smoke_test.py` checks a deployed server end to end (see `DEPLOYMENT.md`). The Docker image, real email and a real MySQL server have still never been run by the author, so the first deployment may need a fix. This script shows exactly where.

**Tested.** 72 automated tests pass (new: view-only role cannot change anything, reports count once per student and clear on edit, handouts are seeded and only staff can edit them, notes appear in the export, the hidden key setting, and the 3,000 student scale check). Browser check at phone and desktop width of the role picker, the HOD view and a handout.

**Files**

| File | Purpose |
|---|---|
| `config/AppProperties.java` | New `app.quiz.reveal-scored` setting. |
| `service/QuizService.java`, `dto/QuizDtos.java` | Hides the key for missed questions on scored tests when configured; `correctIndex` may now be null; topic detail carries the handout. |
| `domain/QuestionReport.java`, `repository/QuestionReportRepository.java`, `web/QuestionReportController.java` | Student reports, one per student per question. |
| `service/QuestionManageService.java`, `web/QuestionManageController.java`, `dto/ManageDtos.java` | Report counts, clearing reports on edit, `PUT /api/faculty/questions/topics/{id}/handout`. |
| `domain/Topic.java`, `seed/DataSeeder.java`, `resources/seed/handouts/*.md` | The `handout` column and its starter text. |
| `repository/AttemptRepository.java`, `service/CohortService.java` | `findLatestScoredForUsers`: a mentor's view reads only their students. |
| `domain/Role.java`, `domain/User.java`, `security/JwtAuthFilter.java`, `config/SecurityConfig.java`, `service/MentorService.java`, `dto/MentorDtos.java` | The view-only role: flag, authority, read-only rule for `GET /api/hod/**`, creation by the admin. |
| `service/UserDataService.java` | Export includes mentor notes; deleting a student removes their reports. |
| `frontend/src/components/Markdown.jsx`, `pages/TopicPage.jsx`, `pages/Manage.jsx`, `pages/Quiz.jsx` | Handout display, handout editor, report button, "answer hidden" message. |
| `frontend/src/pages/Login.jsx`, `App.jsx`, `auth.jsx`, `pages/Hod.jsx`, `pages/Cohort.jsx`, `pages/StudentDetail.jsx` | Four-way login picker (Student, Mentor, Admin, HOD), view-only menus and hidden buttons. |
| `tools/audit_questions.py`, `tools/smoke_test.py` | The question audit and the post-deployment check. |
| `backend/src/test/.../CohortScaleTest.java`, `HiddenKeyTest.java`, `ApiIntegrationTest.java` | The new tests. |

---

## v8.2: closed access, signup approval and a full HOD role

**Who controls whom.** Admin controls HODs, mentors and students. HOD controls mentors and students. A mentor controls their own students. There is no limit on how many mentees a mentor can have.

| Action | Admin | HOD | Mentor |
|---|---|---|---|
| Create or reset an HOD account | yes | no | no |
| Create a mentor, reset a mentor's password | yes | yes | no |
| Approve or reject signups | all | all | only students who chose them |
| Assign students to mentors, delete students, add notes | yes | yes | own students only |
| Add a mentee, reset a student's password | yes | yes | own students only |

**Closed access.** Nobody can use the app just by finding the website. A student signs up, must pick a mentor, and then waits. The account cannot log in (HTTP 403 with a clear message) and does not appear in any list or score until the mentor, an HOD or the Admin approves it. Rejecting deletes the account. Accounts made by staff are approved at once. Accounts that existed before v8.2 stay approved (the new column defaults to true).

**Files changed in v8.2 (backend, `com.jmit.preplacement`)**

| File | What changed |
|---|---|
| `domain/User.java` | New `is_approved` column (default true). |
| `repository/UserRepository.java` | Queries for approved students only, and for pending ones. |
| `service/AuthService.java` | `register` now creates a pending account and returns `{pending, message}` (no token). `login` refuses unapproved students. `mentorChoices()` feeds the signup dropdown. |
| `service/MentorService.java` | `pending`, `approve`, `reject`; `createMentor` and `resetAnyPassword` now apply the Admin-only rules; every student list ignores pending students. |
| `service/UserDataService.java` | `rejectPending` removes an unapproved account and writes an audit line. |
| `web/AuthController.java` | Public `GET /api/auth/mentors` (names only). |
| `web/HodController.java`, `web/FacultyController.java` | `GET /pending`, `PUT .../approve`, `DELETE .../signup`. |
| `config/SecurityConfig.java` | `/api/hod/**` is open to Admin and HOD; the Admin-only checks live in `MentorService`. |

**Frontend:** `pages/Login.jsx` (mentor dropdown, "Request account", confirmation message), `components/Pending.jsx` (new approval table, shown on the Department and My mentees pages), `pages/Hod.jsx` and `pages/Cohort.jsx` (HOD no longer view-only; HOD creation only for Admin), `api.js`, `auth.jsx`.

**Tests:** 75 automated tests, including signup approval and the Admin/HOD/mentor permission rules.

---

## v8.3: ready for 200 mentors and 5,000 students

I asked the question "will it survive?" and answered it with a load test instead of a guess. The test found one real bug and two weak spots, all fixed here.

**How it was tested.** `tools/loadtest/seed_h2.sql` fills a fresh dev database with 200 mentors, 5,000 students and 100,000 quiz attempts. `tools/loadtest/load_test.py` then runs students (login, open topics, take quizzes, send activity pings) while mentors and admins refresh their pages. The sandbox had 2 CPUs shared with the test program, which is harsher than a real server. MySQL could not be installed in the sandbox, so the test ran on H2; MySQL results will differ.

**What the test found and what changed**

| Finding | Cause | Fix |
|---|---|---|
| **Bug: the whole app froze under load** (every request waited 30 s, then failed) | An activity ping held one database connection and asked for a second one for the daily counter. About ten overlapping pings used up all 10 connections and waited on each other. | `service/ActivityService.java`: the ping now commits and releases its connection first, then writes the daily counter. Pool raised to 20 in `application.properties`. A regression test fires 60 pings and 60 logins at once. |
| Logins starved everything else | Password hashing costs about 0.1 s of one CPU core, and each login held a database connection while hashing. | `service/AuthService.java`: at most one hash per CPU core runs at a time, waiting logins hold nothing, and the database work happens before and after the hash. If the server stays too busy for 20 s a login gets "try again in a moment". |
| Department page was 1.7 MB | It sent all 5,000 students every time. | The student table is paged (50 per page) with a search box and server-side filters. Band totals and weakest topics still describe the whole group. CSV export still downloads everyone. |
| Department calculation read 100,000 full records | It loaded whole Attempt objects. | `repository/AttemptRepository.java` now returns only five numbers per row and `service/TopicScoring.java` scores from them (tested to give the same results). |
| Mentor table and student table each repeated the same heavy calculation | Two separate requests. | `service/CohortService.java` keeps the whole-department result for 10 seconds in production (`app.cohort.cache-seconds`), and clears it the moment a mentor, assignment, approval or deletion changes. |

**Other files changed:** `dto/CohortDtos.java` (adds total, page, size, batch names), `web/HodController.java` and `web/FacultyController.java` (new `q`, `inactive`, `page`, `size` parameters), `service/MentorService.java` and `service/UserDataService.java` (clear the cache when people change), `frontend/src/pages/Cohort.jsx` (search box, Previous/Next, "Showing 51-100 of 4,980"), `frontend/src/api.js`.

**Measured (sandbox, 5,000 students, 100,000 attempts)**

| Request | Before | After |
|---|---|---|
| Admin department page, first screen | 1,741 KB, 0.46 s | 18 KB, 0.11 s |
| Mentor's own list (25 students) | 0.02 s | 0.02 s |
| Student opens topics / progress | 0.01 s | 0.01 s |
| Under load (60 students at once plus mentors and admins), quiz and save | frozen with errors | 95% of requests under 150 ms, 0 errors |

**Honest limits.** One login takes about 0.1 s of CPU, so two cores handle about 20 logins a second. A whole class logging in within a few seconds will queue; spread over a minute it is fine. The department calculation is CPU-heavy and slows down when the server is saturated. The free Oracle server can be resized to 4 CPUs at no cost if needed. The tests in this repo: 81, all passing.


## v9.0 – Placement notice board

Companies come to campus to hire; the Admin and HOD now post those opportunities in the app instead of relying on
chat groups. Everyone logged in can read them; students and mentors cannot post.

**Who can do what**

| Action | Student | Mentor | HOD | Admin |
|---|---|---|---|---|
| Read the board | own batch + everyone-notices | all | all | all |
| Post, edit, close, pin, delete | no | no | yes | yes |

**Files added or changed (and why)**

- `domain/Notice.java` – the `notices` table: title, company, role, details, eligibility, drive date, apply-by date,
  apply link, optional target batch, pinned, closed, author, created time.
- `repository/NoticeRepository.java` – one query, `findBoard()`, sorted pinned first, open before closed, newest
  first; the author is fetched in the same query (no N+1).
- `dto/NoticeDtos.java` – request and response shapes. `applyLink` is validated to `http://` or `https://` only, so a
  `javascript:` link cannot be planted on a page every student opens.
- `service/NoticeService.java` – the rules: a student sees a notice if it is for everyone or for their own batch
  (case-insensitive); staff see all. Computes "new" and "deadline passed". If "email students" is ticked, the eligible
  approved students are queued and emailed one by one on a single background thread with a short pause
  (`app.notices.mail-pause-ms`, default 200 ms), so posting returns at once and the mail provider's daily limit
  (Brevo free: about 300 a day) is not hit in a burst. Every change goes to the audit log.
- `web/NoticeController.java` – `GET /api/notices`, `GET /api/notices/count`, `POST /api/notices/seen`, and the
  admin-side `POST`, `PUT /{id}`, `PUT /{id}/closed`, `DELETE /{id}`.
- `config/SecurityConfig.java` – the write endpoints require HOD or VIEWER (Admin or HOD); reading needs only a login.
- `domain/User.java` – new nullable column `notices_seen_at`, used for the "new" badge.
- Frontend: `pages/Notices.jsx` (board plus post/edit form), `api.js` (notice calls), `App.jsx` (Notices tab for every
  role with a live count badge, and the `/notices` route).
- Tests in `ApiIntegrationTest`: permissions, input validation and unsafe links, batch targeting, the new badge,
  email recipients (only approved students of the right batch), edit and delete. 86 tests pass.

**Architecture note (for interviews):** this is a small publish/subscribe-style feature built on the existing layers:
controller (HTTP and security) → service (visibility rules, background email queue) → repository (one fetch-join
query). The email queue is deliberately a single-thread executor: simple, ordered, rate-friendly. Its limit is that
queued emails are lost if the server restarts mid-send; for larger volumes a persistent queue table would be the
next step.

## v9.1 – Edit and delete mentors and students

Until now an account could be created but not corrected, and a mentor could not be removed when they left JMIT.

**Rules** (enforced on the server, not just hidden in the screens)

| Action | Mentor | HOD | Admin |
|---|---|---|---|
| Edit / delete own mentees | yes | - | - |
| Edit / delete any student | no | yes | yes |
| Edit / delete a mentor | no | yes | yes |
| Edit / delete an HOD | no | no | yes |
| Edit / delete the Admin, or yourself | never | never | never (own name via Account page) |

- Deleting a mentor keeps their students (they become unassigned so the HOD can reassign them), deletes the private
  notes that mentor wrote, and keeps placement notices they posted on the board under the person who deleted them.
- Deleting a student removes all their quiz history, notes and activity (same as before, now also available to mentors for
  their own mentees).
- Changing an email checks it is not already used. Login tokens identify a person by id, so a changed email never
  logs them out, and a deleted person's token stops working at once.
- Every edit and delete is written to the audit log (`account.edit`, `account.delete-staff`, `account.delete-by-mentor`).

**Files:** `MentorService` (rules: `editAccount`, `editMentee`, `deleteStaff`, `deleteMentee`), `UserDataService.deleteStaff`
(cleanup in the right order for the database's foreign keys), `HodController` (`PUT /api/hod/users/{id}`,
`DELETE /api/hod/mentors/{id}`), `FacultyController` (`PUT /api/faculty/mentees/{id}`, `DELETE /api/faculty/mentees/{id}/account`),
`MentorNoteRepository.deleteByAuthorId`, `NoticeRepository.reassignAuthor`, frontend `components/EditAccount.jsx` (one form
shared by all three roles), Edit/Delete buttons in `Hod.jsx` and `Cohort.jsx`. 3 new tests; 89 pass.

## v9.2 – Quick fill for placement notices

Posting a notice by typing every field took too long. The notice form now has a "Quick fill" box: paste the company's
email, click Auto-fill, check the fields, post.

- `frontend/src/components/parseNotice.js` – reads the email text with plain rules (labels like "Role:" and "Last date:",
  sentences like "X is hiring for the position of Y", dates in Indian day-first style, the link nearest to "apply").
  It returns only what it found and lists what is missing. It runs in the browser: nothing is sent anywhere until the
  person clicks Post, and no AI service or Gmail access is involved, so there is no cost and no privacy risk.
- `frontend/src/pages/Notices.jsx` – the paste box (it fills the form at the moment of pasting, no extra click) and the message that says what was filled and what is still missing.
- `frontend/tests/parseNotice.test.mjs` – checks for the parser. Run with `node tests/parseNotice.test.mjs`.

Design choice for interviews: a deterministic parser was preferred over an AI call because it is free, instant,
private and predictable; the person reviews the result, so a missed field costs a few seconds, not a wrong notice.
The natural upgrade is an optional AI extraction endpoint for messy emails.

## v9.3 – Notices come to the student

Students should not have to look for placement information. Open notices now appear at the top of the student's home
screen: the company, role, a red-flagged "N days left to apply" when the deadline is within a week, a "New" marker for
notices they have not opened, and direct Read details / Apply buttons.

- `frontend/src/components/NoticeStrip.jsx` – the home-screen card. It reuses the board endpoint (`GET /api/notices`),
  hides closed and past-deadline notices, puts notices closing within 7 days first, and shows at most three.
- `frontend/src/pages/Dashboard.jsx` – places the card above the readiness score.
- Already in place from v9.0: the menu badge with the number of new notices, and the optional email to eligible students.

## v9.4 — Students cannot delete; ACID guarantees

**Students can no longer delete anything.** `DELETE /api/me` and `UserDataService.deleteSelf` are gone, and the "Delete my account" form was removed from `frontend/src/pages/Account.jsx` (`api.js` lost `deleteMe`). Students keep "Download my data". Accounts and quiz history are removed only by the Admin, the HOD, or the student's own mentor (`HodController`, `FacultyController` → `MentorService`/`UserDataService`), and every removal is written to the audit log. `Privacy.jsx` says so. Test: `studentsCanExportButNeverDeleteTheirOwnAccountOrHistory`.

**How the database rules (ACID) are met**
- **Atomicity:** every write path is a `@Transactional` service method (`MentorService`, `UserDataService`, `QuizService.submit`, `NoticeService`…). Deleting a student removes quiz history, notes and activity in one transaction: all of it or none. Emails are queued only after the work is done.
- **Consistency:** foreign keys, `NOT NULL` columns and unique keys (`uk_users_email`, one report per user per question, one activity row per user per day) stop bad data at the database, and the services validate before writing.
- **Isolation:** MySQL runs at REPEATABLE READ (set in `docker-compose.yml`). The one read-modify-write on a shared row (time-spent counter in `ActivityService.ping`) now takes a row lock (`UserRepository.findByIdForUpdate`), and counters such as `times_answered` use atomic `set x = x + 1` updates, so simultaneous requests cannot overwrite each other.
- **Durability:** MySQL InnoDB with `innodb_flush_log_at_trx_commit=1` and `sync_binlog=1` (fsync at every commit) on the `dbdata` Docker volume.

**No self-signup (v9.4).** `POST /api/auth/register` and the public `GET /api/auth/mentors` were removed (`AuthController`, `AuthService.register/mentorChoices`, the `RegisterRequest/MentorOption/RegisterResult` DTOs, their `SecurityConfig` permit-all entries). `frontend/src/pages/Login.jsx` is now login-only and tells students that their mentor creates the account. The only way a student account appears is `MentorService.addMentee` (mentor, with a temporary password shown once) or the HOD/Admin; the student accepts the privacy notice on first login. The approval endpoints stay only so any signup already waiting on a live database can still be approved or rejected. Tests create students directly through `makeStudent(...)`; `studentsCannotOpenAnAccountThemselvesOnlyStaffCreateThem` proves the old endpoints are gone.

**v9.5 — Mukand/JMIT theme and a desktop login (frontend only).** `frontend/src/styles.css`: the colour variables at the top moved from green to the logo's royal blue (`--brand`) with a gold accent (`--accent`), in light and dark mode, so every page (header, tabs, buttons, charts) follows the college colours from one place. Non-technical bars use burnt orange so they stay distinct from the blue. `frontend/src/pages/Login.jsx` is a two-panel page: a navy brand panel with the four things the app offers (hidden on phones except a slim header) and the login card on the right. `index.html` `theme-color` matches. No backend change.

**v9.6 — Student home with streak, level, weekly goal and badges.**
- `service/RewardsCalculator.java` (new, pure logic, no Spring): from a student's attempts it works out the daily practice streak (India time; a streak stays alive until the day ends), the longest streak, quizzes this week (goal 3, resets Monday), points (10 per finished quiz + 1 per correct answer), level (100 points each) and eight badges. Nothing is stored; it is calculated from the existing attempts, so there is no new table and no migration. Test: `RewardsCalculatorTest`.
- `repository/AttemptRepository.rewardRows` (new query: takenAt, score, total, scored, track, topic id), `service/ProgressService.dashboard` adds a `rewards` object, `dto/ProgressDtos.java` gains `Rewards` and `Badge`.
- `frontend/src/pages/Dashboard.jsx` rebuilt: greeting hero with an animated readiness ring and a "Continue where you left off" button, three stat cards (streak, level, weekly goal), the notices strip, topic bars that open the quiz, a badge shelf (earned in gold, locked ones greyed), recent attempts. `components/ui.jsx` gains the animated `Ring` and an `Icon` set; `styles.css` has the new styles and respects "reduce motion".
- Deliberately not included: a batch leaderboard. Showing students each other's scores is a privacy decision for JMIT to make; it can be added as opt-in later.

**v9.7 — Mentor and Admin dashboards.**
- `service/CohortInsights.java` (new, pure logic): from every student in the group it works out the headline numbers (students, average readiness, interview-ready, inactive 7+ days, never logged in, not started), how many students fall in each readiness range (0-19 ... 80-100) and a "Needs attention" list (never logged in or away 14+ days = urgent, away 7+ days or logged in with no quiz = soon, readiness under 40 = watch; most urgent first, six shown). It always describes the whole group, not just the page of the table. Test: `CohortInsightsTest`.
- `dto/CohortDtos.java` gains `Insights` and `Attention`; `service/CohortService.java` adds them to every cohort response (mentor "My mentees" and Admin/HOD "Department overview").
- `frontend/src/components/Insights.jsx` (new): the KPI strip, the readiness-spread column chart, the Needs-attention list (with a Remind button that reuses the existing reminder), and `MentorCompare` (Admin/HOD: one thin bar per mentor, ordered by average readiness). Charts follow one rule set: one hue for magnitude, status colours only with labels, thin rounded bars, direct value labels, hover tooltips, and a screen-reader description.
- `pages/Cohort.jsx` and `pages/Hod.jsx` use them in place of the three plain count cards; `components/ui.jsx` gains four icons; `components/Pending.jsx` wording updated for the no-self-signup rule.

## v9.8 — Whole college: departments, bulk enrolment, first-login password, nightly backups

### Architecture of the department model (read this first)
One database, one app, many departments. A **department** (BCA, BBA, MBA, B.Tech…) is a row in the `departments` table. People and content point at it with a nullable `department_id`:

| Thing | `department_id` means |
|---|---|
| Student, mentor, HOD | the department they belong to |
| Admin (placement cell, `is_head`) | always empty = college level, sees every department |
| Topic | empty = **shared** by all (soft skills, interview prep); set = only that department's technical topic |
| Notice | empty = every department; set = that department only |

Rules that follow, enforced on the **server** (the screens only mirror them):
- **Admin** sees and changes everything and may narrow any list to one department.
- **HOD** and **mentor** see only people and topics of their own department. A person or topic of another department answers *404 Not found*, so its existence is not revealed.
- A student's department comes from the mentor who creates them; a mentor can only be given students of their own department.
- Only the Admin creates/renames/deletes departments, moves people between departments, reads the audit log, and posts college-wide notices.

```
Browser (React)  ──JWT──▶  Controller  ──▶  Service  ──▶  Repository ──▶ MySQL
                                         │
                       DepartmentScope ──┤  "may this staff member touch this person?"
                       TopicAccess ──────┘  "may this person see this topic?"
```
All the department checking lives in two small classes so no screen can forget it.

### Backend files
- `domain/Department.java` (new) – the entity: id, unique `code` (e.g. BCA), unique `name`.
- `repository/DepartmentRepository.java` (new) – lookups by code/name, counts.
- `domain/User.java`, `domain/Topic.java`, `domain/Notice.java` – each gained a `department` link (`Topic.visibleTo(departmentId)` is the one rule for shared-or-own). `User` also gained `mustChangePassword`.
- `seed/DepartmentMigration.java` (new) – runs once on the first start after upgrading (only when the departments table is empty): creates **BCA**, moves every existing student/mentor/HOD and every technical topic into it, leaves soft-skills topics shared and the Admin at college level. Safe to run again (does nothing). A fresh install gets the same BCA default.
- `service/DepartmentScope.java` (new) – `of(me)` gives a caller's department (null for the Admin); `sees(me, person)` / `require(...)` are the guard used by every staff action. `service/TopicAccess.java` (new) – the same for topics (`visible`, `require`, `requireCurrent`).
- `service/DepartmentService.java` (new) – create/rename/delete (a department with people or topics cannot be deleted); `requireOrOnly` picks the only department automatically on a one-department install so the Admin is never asked.
- `service/TopicAdminService.java` (new) – an HOD adds a technical topic for their own department; the Admin adds shared or per-department topics. `web/DepartmentController.java` (new) exposes both under `/api/hod/…`.
- `service/MentorService.java` – every list and action is department-scoped (cohort, mentor list, pending, assign, edit, delete, reset, create mentor); new `moveDepartment` (Admin only). The cohort cache key now includes the department so one department never sees another's cached numbers.
- `service/QuizService.java`, `ProgressService.java`, `CohortService.java`, `QuestionManageService.java`, `VideoService.java` – students and staff only see/practise/manage topics visible to them, and a student's readiness counts only the topics their department can see.
- `service/NoticeService.java` – notices carry a department; an HOD posts for their own department only.
- `service/InsightService.java`, `NudgeService.java`, `UserDataService.java`, `web/HodController.java`, `web/InsightController.java` – scope checks added; the audit log is Admin-only (it spans departments).
- `service/BulkEnrolService.java` (new) + `POST /api/faculty/mentees/bulk` – pasted "name, email, batch" lines (commas or Excel tabs, up to 300). Deliberately **not** transactional: each line is its own transaction via `MentorService.addMentee`, so one bad line fails alone. Optional welcome emails are queued on a background worker.
- First-login password: accounts made by staff, and staff password resets, set `mustChangePassword`; `AuthService.changePassword` and the reset-by-link flow clear it; `UserInfo.passwordChangeNeeded` tells the frontend. (The screen enforces it; the server still lets a temporary-password session call the API, which is the same trust level as before.)

### Frontend files
`components/Departments.jsx` (Admin: departments table + add-topic form), `components/BulkAdd.jsx` (paste list, result per line, save passwords as a file), `components/ForcePassword.jsx` (the "choose your own password" screen shown instead of the app), plus changes in `pages/Hod.jsx` (department picker, department column, move-to menu), `pages/Cohort.jsx`, `pages/Notices.jsx` (department picker), `App.jsx` (audit link Admin-only, forced-password gate) and `api.js`.

### Tests (93 pass)
`DepartmentIsolationTest` proves two HODs cannot see, remind, reset, edit, delete or reassign each other's people, that topics and notices are shared-or-own, and that only the Admin moves people. `EnrolmentTest` proves bulk add (good and bad lines together, welcome emails queued) and the forced password change. Existing tests were updated for the two intended changes: an HOD can no longer read the audit log, and the Admin account is invisible (404) to an HOD.

### Backups (`tools/`)
`backup.sh` makes a compressed, consistent dump (`--single-transaction`), checks that it is complete before keeping it, and keeps the newest 14. `install-backup.sh` schedules it nightly at 02:30 and runs one immediately. `restore.sh <file>` asks you to type RESTORE, saves a safety copy first, then replaces the database. Backups live on the same server, so copy them off now and then.

### v9.8.1 — Super admin and department admins
Two levels of control. **Super Admin** (the `is_head` account, no department) controls every department. **Department Admin** (HOD, `is_viewer`, one department) runs their own department's mentors, students, topics and notices. `PUT /api/hod/users/{id}/department-admin` (`MentorService.setDepartmentAdmin`) nominates a mentor as department admin or steps one down: the super admin in any department, an HOD only inside their own department and never for themselves; a mentor cannot nominate anyone. Roles are read from the database on every request, so the change applies at once. A new department admin manages people instead of mentoring, so their own students become unassigned. Screens: a "Make dept admin / Make mentor" button in the mentor table (`pages/Hod.jsx`); labels renamed to Super Admin / Department Admin. Test: `departmentAdminsAreNominatedBySuperAdminOrTheirOwnHodNeverAcrossDepartments`.

## v9.9 — Placement outcomes, reports, installable app, timed mock tests

### Architecture of the four features
```
Placement outcomes   React /placements ─► PlacementController ─► PlacementService ─► PlacementRepository ─► placements table
                                              (scope check via DepartmentScope)     PlacementStats (pure maths, unit-tested)
Reports              React /report ─► existing cohort/insight/placement endpoints (+ /api/hod/placements.csv) ─► browser print = PDF
Installable app      manifest.webmanifest + sw.js (service worker) + icons ─► "Add to home screen"
Timed mock tests     React /mock/:topicId ─► MockTestController ─► MockTestService ─► QuizService (same questions, same grader)
                                                                   └► mock_sessions table (server-side clock)
```
Design decisions worth explaining in an interview:
- **Who sees placements.** A student sees only their own offers; a mentor sees offers of their own mentees; a Department Admin sees their department; the Super Admin sees everything. Scope is enforced in `PlacementService` with the same `DepartmentScope` used elsewhere, never in the browser.
- **Honest statistics.** A student with several offers counts once as "placed" and once (best offer) in average/median; highest is over all offers. Placement % = placed students / approved students.
- **Mock-test clock is server-side.** `mock_sessions.started_at` is written when the test is handed out. Submit is single use, must come within limit + 20 s grace, only accepts the questions that were handed out, and then calls the normal `QuizService.submit`, so scoring, hidden answer key and readiness numbers are identical to ordinary tests. The browser countdown is only a convenience; it cannot buy extra time.
- **PDF without a PDF library.** The Reports page is print-styled; the browser's "Save as PDF" produces the file. Excel files are CSV with a UTF-8 byte-order mark and formula-injection protection (`CsvExport.cell`).
- **PWA caching is cautious.** The service worker never touches `/api`, so nobody sees stale marks; pages are network-first, built assets cached on use.

### Files added or changed
Backend (`backend/src/main/java/com/jmit/preplacement/`):
- `domain/Placement.java`: one job offer (student, company, role, package in LPA, date, who recorded it).
- `repository/PlacementRepository.java`: queries, bulk delete for a removed student, clears the recorder when a staff account is removed.
- `dto/PlacementDtos.java`: request/response shapes (offer input and view, per-department stats, top companies).
- `service/PlacementStats.java`: pure calculation of rate, average, median, highest, top recruiters.
- `service/PlacementService.java`: scoped list, add (by student email), delete, stats.
- `web/PlacementController.java`: `/api/placements` (GET, POST, DELETE) and `/api/hod/placements/stats`.
- `service/CsvExport.java` and `web/InsightController.java`: `placements.csv` download for Admin/HOD.
- `domain/MockSession.java`, `repository/MockSessionRepository.java`: the timed-test record.
- `service/MockTestService.java`: start (limit = 60 s per question, minimum 10 questions) and submit (clock, single use, question check, delegates grading).
- `web/MockTestController.java`: `POST /api/mock/start`, `POST /api/mock/{id}/submit`.
- `service/UserDataService.java`: deletes a student's placements and mock sessions with them.
- Tests: `PlacementStatsTest`, placement scope test in `DepartmentIsolationTest`, `MockTestTest` (single use, late, foreign question, other student's session). 98 tests in all.

Frontend (`frontend/`):
- `public/manifest.webmanifest`, `public/sw.js`, `public/icon-192.png`, `public/icon-512.png`, `index.html`, `src/main.jsx`: installable app.
- `src/components/InstallApp.jsx` (shown on the Account page): install button on Android/desktop, hint for iPhone.
- `src/pages/Placements.jsx`: student "My offers"; staff add/remove offers; Admin/HOD statistic cards and department table.
- `src/pages/Report.jsx`: department/college summary, Excel downloads, "Print / Save as PDF".
- `src/pages/Quiz.jsx` (`MockQuiz`, `Clock`), `src/pages/TopicPage.jsx` ("Timed mock" button per level), `src/api.js`, `src/App.jsx` (routes and menu links).

## v10.0 — Coding practice (write, run and submit programs)

### Architecture
```
Browser (CodingProblem.jsx: editor, Run, Submit)
   │  HTTPS /api/coding/...
   ▼
Spring Boot app ── CodingController ─► CodingService ─► MySQL (problems, test cases, submissions)
                                           │  RunnerClient (HttpRunnerClient)
                                           ▼  private "sandbox" network (internal: no internet)
                              runner container (runner.py): compile + run + limits ─► verdict per test case
```
Why a separate runner container: students' programs are untrusted code. The app server never executes them. The runner
has no internet (internal Docker network), a read-only filesystem, no capabilities except dropping privileges, a memory,
process and CPU cap, and runs each program as a different unprivileged user id with its own temp folder, so one program
cannot read another student's code. Limits per run: 2 s CPU (per problem), 256 MB (Java: -Xmx128m), 64 KB output, 1 MB files.
Two programs run at a time; others wait up to 30 s (a small free server), and each student may run 12 times a minute.

How judging works: **Run** uses only the sample cases and saves nothing. **Submit** (students only) uses all cases and saves
the result. A program is ACCEPTED only if every case passes. Hidden cases never reach the browser: the API returns only
pass/fail for them. Output is compared after trimming spaces at line ends. Verdicts: ACCEPTED, WRONG_ANSWER, TIME_LIMIT,
RUNTIME_ERROR, COMPILE_ERROR. Languages: Python, C, C++, Java (class must be `Main`).

Who sees what: shared problems (department empty) are visible to everyone; a problem added by a mentor or Department Admin
belongs to that department only; the Super Admin chooses a department or "all". Staff can hide or delete a problem.

### Files added or changed
- `runner/runner.py`: the sandboxed runner (HTTP on port 9000): compile, run with limits, compare output.
- `runner/Dockerfile`: image with Python, gcc, g++ and Java 17. `runner/selftest.py`: checks all four languages and that infinite loops, memory hogs and crashes are stopped.
- `docker-compose.yml`: new `runner` service (hardened, internal network only) and `RUNNER_URL` for the app.
- `tools/build_coding_seed.py`: builds the 22 starter problems. Expected outputs come from running a reference solution, so they cannot contain typing mistakes.
- `backend/.../seed/coding.json` (generated) and `seed/CodingSeeder.java`: loads the starter problems once, when there are none.
- `domain/CodingProblem.java`, `CodingTestCase.java`, `CodingSubmission.java` and the three `repository/Coding*Repository.java`: the data.
- `dto/CodingDtos.java`: request/response shapes (no field can carry a hidden case).
- `service/RunnerClient.java` (interface), `HttpRunnerClient.java` (real), `CodingService.java` (rules, verdicts, rate limit, staff actions).
- `web/CodingController.java`: `/api/coding/**` for everyone, `/api/faculty/coding/**` to add, hide or delete problems.
- `config/SecurityConfig.java`: Department Admins may also use `/api/faculty/coding/**`. `service/UserDataService.java`: a removed student's submissions go with them.
- Tests: `CodingPracticeTest` (fake runner: verdicts, hidden cases stay hidden, only students submit, staff add problems).
- Frontend: `pages/Coding.jsx` (list, filters, staff add form), `pages/CodingProblem.jsx` (editor, Run, Submit, history), `api.js`, `App.jsx` (menu "Coding").

After deploying, check the runner on the server: `docker compose exec runner python3 /app/selftest.py` (all lines should say PASS).

## v10.1 — B.Tech coding pack and "TCS & Infosys" hiring guide

### What changed and why
- **42 new coding problems** (arrays, hashing, strings, stacks, binary search, dynamic programming, matrices, graphs, bit tricks) in the style of company coding rounds. All are original: classic algorithm ideas with our own wording and input formats. Existing starter problems are untouched; there are now 64 problems.
- **Expected outputs cannot be wrong.** `tools/coding_btech.py` holds a reference function per problem. For the trickier ones a second, independent brute-force method and a random-input generator are run 200 times; the build stops if the two ever disagree (this already caught a faulty test generator). All 268 test cases were also run through the real runner with Python solutions to confirm they pass inside the time limits.
- **Packs are loaded once.** `CodingSeeder` loads `seed/coding-starter.json` and `seed/coding-btech.json`; a row in the new `seed_markers` table remembers each loaded pack, so a problem staff delete never comes back, and a future pack is added to an existing database automatically.
- **Hiring guide** (`/hiring`, menu "TCS & Infosys"): stages, roles and how to prepare in this app for TCS (NQT; Ninja, Digital, Prime) and Infosys (Systems Engineer, Specialist and Power Programmer, InfyTQ, HackWithInfy). It is plain data in `frontend/src/content/hiring.js`, with a "checked" date and source links, so a faculty member can update it each hiring season without touching the page. Honest gap shown on the page: aptitude (numerical, reasoning, verbal) practice is not in the app yet.
- Coding list now filters by topic and has a search box.
- Dashboard topic links open the topic page (choose a level) instead of failing with "Choose a level".

### Files
- `tools/coding_btech.py` (new): the 42 problems, reference functions, brute-force checkers, random generators.
- `tools/build_coding_seed.py`: now builds one JSON file per pack, runs the cross-checks, and refuses any test case over 60 KB (MySQL TEXT columns hold 64 KB).
- `backend/.../seed/coding-starter.json`, `coding-btech.json` (generated), `seed/CodingSeeder.java` (pack loader), `domain/SeedMarker.java`, `repository/SeedMarkerRepository.java`.
- `frontend/src/content/hiring.js`, `frontend/src/pages/Hiring.jsx`, `pages/Coding.jsx` (filters), `pages/Dashboard.jsx` (link fix), `App.jsx` (route and menu).
- `docker-compose.yml`: the runner's `/tmp` is mounted with `exec` (Docker mounts tmpfs as no-execute by default, which stopped compiled C, C++ programs).

## v10.2 — AI, ML & Deep Learning topic

### What changed and why
- **A new technical topic, "AI, ML & Deep Learning"**, for interview basics that fresher interviewers now ask: AI vs ML vs DL, types of learning, data preparation, common algorithms, model evaluation (precision, recall, F1, overfitting), neural networks, and LLMs / generative AI / responsible AI. It has 57 questions in 6 sections at Beginner, Intermediate and Advanced level, a handout (with a "likely interview questions" list), and four short notes.
- **It works exactly like every other topic**: levels, section practice, timed mocks, handout, the dashboard bar, weakest-topic suggestion, department reports. No new screens or tables were needed, which is the point of the topic-from-data design (see "Seed data" above).
- **Shared by all departments.** The topic has no department, so a B.Tech or other department sees it too. `DepartmentMigration` has a `SHARED_CODES` set (currently only `ai`) so a fresh install behaves the same as the live site, where the topic is added after the migration has already run.
- **Readiness note:** a technical topic a student has not tried counts as 0 in the technical average, so existing students' technical percentage dips slightly until they try the new topic. This is the app's normal rule for every topic.
- **Fixed a stale line** on the TCS & Infosys page: it said aptitude practice was not in the app, but the Aptitude & Reasoning topic already exists. Those rows now link to Practice.

### Architecture (nothing new, on purpose)
`tools/question-bank/bank_ai.py` (questions) → `build.py` (shuffles options, runs every code question and fails the build if a stated answer differs from the real output) → `all_questions.json` → `export_topic.py ai` (copies the topic into `seed/topics.json`) → `DataSeeder` adds the topic, its handout (`seed/handouts/ai.md`) and its questions on the next start. Existing topics, edited questions and student attempts are never touched. A deployed site picks the topic up automatically when the new version starts.

### Files
- `tools/question-bank/bank_ai.py` (new): the 57 questions. Arithmetic answers use `verify` expressions (precision 40/50, recall 30/40) and code answers use `run=True` (min-max scaling, 80/20 split, linear prediction, ReLU, sigmoid), so all are machine-checked.
- `tools/question-bank/build.py`: registers the `ai` bank. `tools/question-bank/export_topic.py` (new): writes one topic into `topics.json` without disturbing the others (the topic name, blurb and notes are kept in its `META`).
- `backend/src/main/resources/seed/topics.json`: now 13 topics. `seed/handouts/ai.md` (new): the handout.
- `backend/.../seed/DepartmentMigration.java`: the `SHARED_CODES` rule. `ApiIntegrationTest`: topic count 12 → 13 (two assertions).
- `frontend/src/content/hiring.js`: aptitude rows now link to Practice, and the Prime row points to the new topic.
- Tests: all 100 pass.

## v10.3 — GATE CSE and government / banking exam preparation

### What changed and why
- **Five new topics** in a new "Exam preparation" group, for students who also prepare for GATE (B.Tech CSE), banking exams or government exams: **GATE CSE** (10 subjects, 60 questions), **Quantitative Aptitude (Exams)** (42), **English for Competitive Exams** (36), **General Awareness** (36) and **Banking & Financial Awareness** (36). Each has levels, chapter-wise practice, timed mocks, a handout and notes like every other topic.
- **They do not change placement readiness.** A new column `topics.exam_prep` marks them. `ProgressService` (student score and weakest-topic suggestion) and `CohortService` (mentor and department figures) skip flagged topics, so a student who never opens them is not penalised, and mentors' averages stay about placement. A student's attempts on them are still saved and shown (Dashboard "Exam preparation" card, Practice page group).
- **Why a flag and not a new Track value:** the `track` column is stored as an enum, and on MySQL Hibernate can create it as a native `enum(...)` column, which `ddl-auto=update` does not alter. A new value could fail on the live database. A new boolean column with a default is added safely (the same way `whatsapp_opt_in` was).
- **Shared by all departments.** Exam topics have no department, so every student sees them. `DepartmentMigration` leaves them unassigned.
- **Honest limits.** Current affairs are not included on purpose, because they go out of date. Rates and scheme details in Banking Awareness change, so the handout tells students to check official sources. Only MCQ is supported, so GATE multiple-select and numerical-answer types are practised as MCQs. Concept questions (English, General Awareness, Banking) need a teacher to review them. Every calculated answer in GATE and Quantitative Aptitude was recomputed in Python by `build.py`.

### Architecture (unchanged pipeline)
`bank_*.py` (questions) -> `build.py` (shuffles options, runs every code and arithmetic check, fails on a wrong answer) -> `all_questions.json` -> `export_topic.py gate quant eng gk bankaw` (writes the topics into `seed/topics.json`, with `examPrep: true`) -> `DataSeeder` adds each topic, its handout and its questions at startup, and sets the flag. A live site picks the new topics up when the new version starts; existing data is not touched.

### Files
- `tools/question-bank/bank_gate.py`, `bank_quant.py`, `bank_eng.py`, `bank_gk.py`, `bank_bankaw.py` (new): the questions. `build.py` registers them. `export_topic.py` carries the topic names, blurbs and notes of the new topics.
- `backend/.../seed/handouts/gate.md`, `quant.md`, `eng.md`, `gk.md`, `bankaw.md` (new): the handouts. `seed/topics.json`: 18 topics.
- `domain/Topic.java` (the `examPrep` column), `seed/DataSeeder.java` (`examPrep` in the seed record, applied also to existing topics), `seed/DepartmentMigration.java`, `service/ProgressService.java`, `service/CohortService.java`, `service/QuizService.java`, `dto/ProgressDtos.java`, `dto/QuizDtos.java` (the flag is sent to the screens).
- Frontend: `pages/Dashboard.jsx` (Exam preparation card), `pages/Practice.jsx` (a "Show" drop-down: Technical, Non-technical, Exam preparation, with the count of topics in each; the Exam option appears only when such topics exist).
- Tests (101 pass): new `ExamPrepTest` (the five topics exist and are flagged; a perfect GATE score is saved but readiness, technical, non-technical and the weakest-topic suggestion do not move). `ApiIntegrationTest` topic count is now 18.
