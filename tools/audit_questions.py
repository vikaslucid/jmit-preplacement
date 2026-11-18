#!/usr/bin/env python3
"""
Integrity audit of the seed question bank (backend/src/main/resources/seed/topics.json).

It cannot tell whether an answer is *correct* (only a teacher can), but it finds the mistakes a machine can find:
bad answer index, duplicate options, repeated questions, missing explanations, a correct answer that is always
the longest option, and a lopsided answer position (students learn to guess "C").

Usage:  python tools/audit_questions.py            (prints a report, exit code 1 if any hard error)
"""
import collections, json, pathlib, re, sys

SEED = pathlib.Path(__file__).resolve().parent.parent / "backend/src/main/resources/seed/topics.json"
norm = lambda s: re.sub(r"\W+", " ", s.lower()).strip()      # for question text (loose)
exact = lambda s: s.strip()                                    # for options and code: case, spaces and symbols all matter

topics = json.loads(SEED.read_text(encoding="utf-8"))
errors, warnings = [], []
keys = collections.Counter()
total = 0

for t in topics:
    seen_text = {}
    positions = collections.Counter()
    longest_hits = 0
    for q in t["questions"]:
        total += 1
        k = q.get("key", "?")
        keys[k] += 1
        opts = q["options"]
        ci = q["correctIndex"]
        if not (2 <= len(opts) <= 6):
            errors.append(f"{k}: needs 2-6 options, has {len(opts)}")
        if not (0 <= ci < len(opts)):
            errors.append(f"{k}: correctIndex {ci} is outside the options")
            continue
        if len({exact(o) for o in opts}) != len(opts):
            errors.append(f"{k}: two options are the same")
        if not q["text"].strip():
            errors.append(f"{k}: empty question text")
        if not (q.get("explanation") or "").strip():
            warnings.append(f"{k}: no explanation")
        sig = norm(q["text"]) + "|" + exact(q.get("code") or "") + "|" + "|".join(sorted(exact(o) for o in opts))
        if sig in seen_text:
            warnings.append(f"{k}: same text as {seen_text[sig]}")
        seen_text[sig] = k
        positions[ci] += 1
        if len(opts[ci]) > max(len(o) for i, o in enumerate(opts) if i != ci) + 8:
            longest_hits += 1
    n = len(t["questions"])
    if n:
        top_pos, top_n = positions.most_common(1)[0]
        if len(positions) > 1 and top_n / n > 0.40:
            warnings.append(f"[{t['code']}] answer position {'ABCDEF'[top_pos]} is correct in {top_n * 100 // n}% of questions")
        if longest_hits / n > 0.30:
            warnings.append(f"[{t['code']}] the correct option is clearly the longest in {longest_hits * 100 // n}% of questions")

errors += [f"duplicate key {k}" for k, c in keys.items() if c > 1]
print(f"Checked {total} questions in {len(topics)} topics.")
print(f"{len(errors)} errors, {len(warnings)} warnings.")
for e in errors[:50]:
    print("ERROR  ", e)
for w in warnings[:50]:
    print("WARNING", w)
if len(errors) > 50 or len(warnings) > 50:
    print("(only the first 50 of each are shown)")
sys.exit(1 if errors else 0)
