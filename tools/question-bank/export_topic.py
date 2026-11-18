"""Copies one topic from all_questions.json into backend/src/main/resources/seed/topics.json.

Usage:  python3 build.py && python3 export_topic.py ai gate quant eng gk bankaw

If the topic code is already in topics.json, only its questions are replaced (name, blurb and notes stay).
If it is new, the entry is created from META below. Other topics are left exactly as they were.
"""
import json, os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
SEED = os.path.join(HERE, "..", "..", "backend", "src", "main", "resources", "seed", "topics.json")

META = {
    "ai": {
        "name": "AI, ML & Deep Learning",
        "track": "TECHNICAL",
        "blurb": "Interview basics of AI, machine learning and deep learning in 6 sections: basics, data, algorithms, evaluation, neural networks, LLMs and responsible AI.",
        "notes": [
            "AI is the goal, machine learning is learning from data, and deep learning is ML with many-layered neural networks.",
            "Supervised learning uses labelled data, unsupervised learning finds groups, and reinforcement learning learns from rewards.",
            "Always test on data the model has not seen. Watch for overfitting, and do not trust accuracy alone on imbalanced data.",
            "Precision = TP / (TP + FP). Recall = TP / (TP + FN). F1 is their harmonic mean.",
        ],
    },
    # Exam-preparation topics: "examPrep" keeps them out of the placement readiness score.
    "gate": {
        "name": "GATE CSE",
        "track": "TECHNICAL",
        "examPrep": True,
        "blurb": "GATE Computer Science practice in 10 subjects: digital logic, architecture, OS, DBMS, networks, theory of computation, compilers, algorithms, discrete maths and engineering maths.",
        "notes": [
            "GATE CS has 65 questions for 100 marks in 3 hours, with MCQ, MSQ and numerical-answer questions. Check the official brochure for the current pattern.",
            "Revise the core subjects first (algorithms, OS, DBMS, networks, TOC, architecture), then engineering mathematics and aptitude.",
            "Numerical-answer questions give no options, so practise calculating exactly: cache and pipeline timing, subnetting, page tables, combinatorics.",
            "Negative marking applies to MCQs, so do not guess blindly.",
        ],
    },
    "quant": {
        "name": "Quantitative Aptitude (Exams)",
        "track": "SOFT_SKILLS",
        "examPrep": True,
        "blurb": "Number system, percentages, ratio, time and work, interest, probability and data interpretation for banking, SSC and state exams.",
        "notes": [
            "Learn tables up to 20, squares up to 30 and cubes up to 15. Speed in calculation decides the score.",
            "Percentage, ratio and average questions are the base of most other topics.",
            "Use the options: estimate first, then check which option fits.",
            "Attempt the questions you are sure of first, and keep the hard ones for the end.",
        ],
    },
    "eng": {
        "name": "English for Competitive Exams",
        "track": "SOFT_SKILLS",
        "examPrep": True,
        "blurb": "Grammar, vocabulary, idioms, error spotting, prepositions and spelling for banking, SSC and state exams.",
        "notes": [
            "Learn the fixed preposition pairs (afraid of, good at, fond of). They are asked again and again.",
            "Read an English newspaper editorial daily to build vocabulary and reading speed.",
            "In error-spotting questions, check subject-verb agreement and tense first.",
            "Keep a notebook of new words with a sentence of your own for each.",
        ],
    },
    "gk": {
        "name": "General Awareness",
        "track": "SOFT_SKILLS",
        "examPrep": True,
        "blurb": "Static general awareness for government exams: polity, history, geography, science, economy and computer basics.",
        "notes": [
            "Static GK (polity, history, geography, science) does not change, so learn it once and revise often.",
            "Current affairs change every month. Follow a good daily news source and revise monthly. This app does not cover current affairs.",
            "Make short notes of dates, articles and firsts, and revise them in the last week.",
            "Read the NCERT books for Classes 6 to 12 for the basics of history, geography, polity and science.",
        ],
    },
    "bankaw": {
        "name": "Banking & Financial Awareness",
        "track": "SOFT_SKILLS",
        "examPrep": True,
        "blurb": "Banking basics, digital payments, monetary policy terms, loans, insurance and markets, and financial inclusion for bank exams.",
        "notes": [
            "Know the role of the RBI, SEBI, IRDAI and NABARD, and which one regulates what.",
            "Learn the policy terms in pairs: repo and reverse repo, CRR and SLR.",
            "Rates and schemes change. Check the latest figures on the RBI website before the exam.",
            "Practise the full forms (UPI, NEFT, RTGS, IMPS, KYC, EMI, NPA) as they are asked directly.",
        ],
    },
}


def main(code):
    with open(os.path.join(HERE, "all_questions.json"), encoding="utf-8") as f:
        questions = json.load(f)[code]
    with open(SEED, encoding="utf-8") as f:
        topics = json.load(f)
    entry = next((t for t in topics if t["code"] == code), None)
    if entry is None:
        entry = {"code": code, **META[code]}
        topics.append(entry)
    elif META.get(code, {}).get("examPrep"):
        entry["examPrep"] = True
    entry["questions"] = questions
    with open(SEED, "w", encoding="utf-8") as f:
        json.dump(topics, f, indent=1, ensure_ascii=False)
    print(f"{code}: {len(questions)} questions written, {len(topics)} topics in total")


if __name__ == "__main__":
    for c in sys.argv[1:]:
        main(c)
