# Question bank tools

Source of every quiz question, plus a checker.

| File | Purpose |
|---|---|
| `qlib.py` | The `q(...)` helper that describes one question: level, text, correct answer, three wrong answers, explanation, optional code |
| `bank_c.py`, `bank_py.py`, `bank_java.py`, `bank_sql.py`, `bank_web.py`, `bank_back.py`, `bank_comm.py`, `bank_inter.py`, `bank_soft.py`, `bank_intv.py` | The questions of each topic, grouped into sections. Each section has Beginner, Intermediate and Advanced questions |
| `build.py` | Shuffles the options (the same way every time), **runs every code question** and refuses to continue if the program's real output differs from the stated answer, then writes `all_questions.json` |

How the check works: C is compiled with gcc, Python is run with python3, Java with javac and java, JavaScript with node, and SQL with SQLite.
Concept questions (for example soft skills) cannot be run, so they need review by a teacher.

Run: `python3 build.py` (needs gcc, python3, a JDK, node).
