B, I, A = "BEGINNER", "INTERMEDIATE", "ADVANCED"
def q(level, text, correct, wrong, why, code=None, run=False, verify=None):
    # verify: a Python expression whose value (as text) must equal `correct` (used for arithmetic questions)
    return dict(level=level, text=text, correct=correct, wrong=wrong, why=why, code=code, run=run, verify=verify)
