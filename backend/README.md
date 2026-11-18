# JMIT Pre-Placement Program: Backend API

REST API for the BCA Pre-Placement Program. Students take topic quizzes and see a placement-readiness score. Faculty see how the whole batch is doing.

Built with Java 17, Spring Boot 3.3, Spring Security (JWT), Spring Data JPA, H2 (development) and MySQL (production).

---

## 1. Architecture

```
  React app (next step)            Spring Boot API (this project)                  Database
 ┌──────────────────┐   HTTPS    ┌──────────────────────────────────────┐     ┌────────────┐
 │ Student screens  │  + JSON    │ web          controllers (thin)      │     │ H2 (dev)   │
 │ Faculty screens  │ ─────────► │ security     JWT filter, roles       │     │ MySQL(prod)│
 └──────────────────┘  Bearer    │ service      rules and grading       │ ──► │            │
                       token     │ repository   database queries        │     │ users      │
                                 │ domain       entities (tables)       │     │ topics     │
                                 │ dto          request/response shapes │     │ questions  │
                                 │ seed         loads topics at startup │     │ attempts   │
                                 └──────────────────────────────────────┘     └────────────┘
```

**Layers, from the outside in.** Each layer only talks to the one below it.

| Layer | Job | Why it is separate |
|---|---|---|
| `web` | Receives HTTP, checks the shape of the input, calls a service, returns JSON | Controllers stay short and contain no business rules |
| `security` | Reads the token, decides who the caller is | Authentication is handled once, before any controller runs |
| `service` | Business rules: grading, scoring, cohort summary | Rules can be tested without HTTP or a database (see `ReadinessCalculatorTest`) |
| `repository` | Talks to the database | Spring Data writes most queries for us |
| `domain` | The tables as Java classes | One place that describes the data |
| `dto` | The exact JSON shapes the API accepts and returns | Entities are never exposed directly, so the password hash and answer key cannot leak by accident |

**Three design decisions worth explaining in an interview**

1. **Grading happens on the server.** `GET /quiz` returns questions without the correct answer or explanation (`QuestionView` has no such fields). The answer key is revealed only in the response to `POST /attempts`. A student cannot read the answers by opening the browser's network tab.
2. **The token holds only the user id.** On every request the filter loads the user from the database and reads the role from there. If faculty demote or delete an account, the change applies immediately instead of waiting for the token to expire.
3. **Scoring rules are configuration, not code.** The 60/40 weighting and the 40/70 cut-offs live in `application.properties` and are applied by one small class, so faculty can change them without touching logic.

**Readiness score.** For each track (technical, non-technical), take the student's *latest* quiz percentage on every topic, counting topics not yet tried as 0, and average them. Readiness = 0.6 x technical + 0.4 x non-technical. Under 40 is "Getting started", 40 to 69 is "Building", 70 and above is "Interview-ready".

**Data model**

```
users (id, name, email*, password_hash, role, batch, created_at)
topics (id, code*, name, track, blurb, notes, sort_order)
questions (id, topic_id -> topics, text, correct_index, explanation, sort_order)
question_options (question_id -> questions, option_order, option_text)
attempts (id, user_id -> users, topic_id -> topics, score, total, answers, taken_at)
                                                                         * = unique
```

---

## 2. Running it

**Needs:** Java 17 or newer and Maven 3.9+. No database install for development.

```bash
mvn test                     # 24 tests
mvn spring-boot:run          # starts on http://localhost:8080 with the "dev" profile
```

Development starts with a file database in `./data` and a demo faculty login: `faculty@jmit.local` / `ChangeMe-Dev-123`. These exist only in the dev profile.

**Try it with curl**

```bash
# register a student
curl -X POST localhost:8080/api/auth/register -H 'Content-Type: application/json' \
  -d '{"name":"Riya Sharma","email":"riya@example.com","password":"Password-123","batch":"BCA-2023"}'

# use the token from the reply
curl localhost:8080/api/topics -H "Authorization: Bearer <token>"
```

**Production** uses `SPRING_PROFILES_ACTIVE=prod` and these environment variables:

| Variable | Meaning |
|---|---|
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | MySQL connection, e.g. `jdbc:mysql://host:3306/preplacement` |
| `JWT_SECRET` | Random string, 32+ characters. The app refuses to start without it |
| `CORS_ORIGINS` | Web address of the React app, comma-separated |
| `ALLOWED_EMAIL_DOMAINS` | Optional. College domains allowed to register |
| `FACULTY_EMAIL`, `FACULTY_PASSWORD`, `FACULTY_NAME` | Optional. Creates the first faculty account at startup. Remove afterwards |

---

## 3. API

| Method and path | Who | What it does |
|---|---|---|
| `POST /api/auth/register` | anyone | Creates a **student** account, returns a token |
| `POST /api/auth/login` | anyone | Returns a token |
| `GET /api/auth/me` | logged in | Current user |
| `GET /api/topics` | logged in | All topics with question count and the student's latest percent |
| `GET /api/topics/{id}` | logged in | One topic with its handout notes |
| `GET /api/topics/{id}/quiz` | logged in | Questions and options, **no answers** |
| `POST /api/topics/{id}/attempts` | logged in | Submit answers. Returns score, correct answers and explanations |
| `GET /api/me/dashboard` | logged in | Readiness, track percentages, topic list, recent attempts |
| `GET /api/faculty/cohort?band=&batch=&sort=` | faculty | Band counts, weakest topics, student table |
| `GET /api/health` | anyone | `{"status":"UP"}` |

Errors use one JSON shape: `{"status":400,"detail":"...","errors":{"password":"..."}}`.

---

## 4. Every file, explained

### Project root

| File | Purpose |
|---|---|
| `pom.xml` | Maven build file. Lists the libraries (web, JPA, security, validation, JWT, H2, MySQL, test tools) and builds a runnable jar |
| `.gitignore` | Keeps build output, local database files and secrets out of Git |
| `README.md` | This document |

### `src/main/java/com/jmit/preplacement/`

| File | Purpose |
|---|---|
| `PreplacementApplication.java` | The `main` method that starts the app and enables settings classes |
| **config/** | |
| `AppProperties.java` | All custom settings (`app.*`) as one validated, typed object. Rejects a short JWT secret at startup |
| `AppConfig.java` | Creates the `ReadinessCalculator` from the settings so services can use it |
| `SecurityConfig.java` | Security rules: which paths are public, which need faculty, stateless sessions, CORS, BCrypt password encoder |
| **security/** | |
| `JwtService.java` | Creates signed tokens and checks them. Returns the user id or nothing |
| `JwtAuthFilter.java` | Runs on every request. Reads the `Authorization` header, loads the user, marks the request as logged in |
| `UserPrincipal.java` | Small record with the caller's id, email, name and role, handed to controllers |
| **domain/** | |
| `User.java` | A student or faculty member. Stores a BCrypt hash, never the password |
| `Role.java` | `STUDENT` or `FACULTY` |
| `Topic.java` | A practice area with handout notes |
| `Track.java` | `TECHNICAL` or `SOFT_SKILLS` |
| `Question.java` | A multiple-choice question with its options, correct index and explanation |
| `Attempt.java` | One graded attempt. History is kept; the latest one drives the scores |
| `Band.java` | `GETTING_STARTED`, `BUILDING`, `INTERVIEW_READY` |
| **repository/** | |
| `UserRepository.java` | Find users by email or role |
| `TopicRepository.java` | List topics in order, check whether a code exists |
| `QuestionRepository.java` | Questions for a topic (options loaded in the same query), question counts per topic |
| `AttemptRepository.java` | Latest attempt per topic for one student, and for every student (cohort view), using SQL "max id per group" |
| **dto/** | |
| `AuthDtos.java` | Register, login and token response shapes, with validation rules (email format, password 8 to 72 characters) |
| `QuizDtos.java` | Topic, quiz, answer, submit and result shapes. `QuestionView` deliberately omits the answer key |
| `ProgressDtos.java` | Dashboard shape |
| `CohortDtos.java` | Faculty cohort shape |
| **service/** | |
| `ReadinessCalculator.java` | The scoring rules as a plain class: averages, weighted readiness, band |
| `AuthService.java` | Registration (students only, optional email-domain limit, duplicate check) and login (same error for unknown email and wrong password) |
| `QuizService.java` | Topic listing, quiz delivery, and grading: validates every answer, counts the score, saves the attempt |
| `ProgressService.java` | Builds a student's dashboard and suggests the weakest topic to practise next |
| `CohortService.java` | Builds the faculty view: per-student scores, band counts, topic averages, filters and sorting |
| `ApiException.java` | An error with an HTTP status (404, 409, 400) and a message safe to show |
| **web/** | |
| `AuthController.java` | `/api/auth/*` |
| `TopicController.java` | `/api/topics/*` including quiz and submit |
| `ProgressController.java` | `/api/me/dashboard` |
| `FacultyController.java` | `/api/faculty/cohort` |
| `HealthController.java` | `/api/health` |
| `GlobalExceptionHandler.java` | Turns every error into the same JSON shape; hides internal details on unexpected failures |
| **seed/** | |
| `DataSeeder.java` | At startup, adds topics from the seed file that are not in the database yet, and creates the first faculty account if configured. Never overwrites existing topics |

### `src/main/resources/`

| File | Purpose |
|---|---|
| `application.properties` | Settings shared by every environment: default profile, scoring rules |
| `application-dev.properties` | Local H2 database, demo faculty login, dev-only secret. Never use in production |
| `application-prod.properties` | MySQL and every secret read from environment variables, nothing stored in the file |
| `seed/topics.json` | The 10 topics, their handout notes and 40 quiz questions with explanations. Edit this file to change content. New topics are added on next start |

### `src/test/`

| File | Purpose |
|---|---|
| `ReadinessCalculatorTest.java` | 5 unit tests for the scoring rules. No Spring, no database |
| `ApiIntegrationTest.java` | 19 end-to-end tests through the real security and database: registration, login, token checks, answer key hidden, grading, latest-attempt-wins, rejected bad submissions, student cannot see faculty data, cohort filters |
| `resources/application-test.properties` | In-memory database and test-only secrets for the tests |

---

## 5. What has been tested

* All 24 tests pass (`mvn test`).
* The packaged jar was started and exercised with real HTTP calls in both profiles.
* In the `prod` profile the app refuses to start without `JWT_SECRET`, restricts registration to the allowed email domains, and does not contain the dev faculty account.
* **Not tested here:** an actual MySQL server. Production was checked with H2 standing in for MySQL. Run the app once against a real MySQL before the pilot.

## 6. Before real students use it

These are known gaps, in rough order of importance.

1. **Run over HTTPS** (a reverse proxy such as Nginx or the hosting platform's TLS). Tokens and passwords must never travel over plain HTTP.
2. **Limit login attempts.** There is no rate limiting yet, so passwords can be guessed repeatedly.
3. **Switch to Flyway migrations.** Production uses `ddl-auto=update`, which is acceptable for a pilot but not for a long-lived system.
4. **Password reset and email verification** do not exist yet. A student who forgets a password needs a faculty-side reset.
5. **Question review.** The 40 starter questions were written by an AI assistant and must be checked by subject faculty before students rely on them.
6. **Student data.** The system stores names, emails and scores of real students. Agree with the institute who may see this and how long it is kept.
7. **Faculty management.** There is one seeded faculty account and no screen to add more faculty or edit questions. Both are natural next features.

## 7. Next steps

React front end (login, dashboard, quiz, interview prep, faculty cohort view) calling this API, then question management for faculty, then video lessons.
