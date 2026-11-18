#!/usr/bin/env python3
"""
Builds backend/src/main/resources/seed/coding-<pack>.json: the coding problems (packs "starter" and "btech") with their test cases.

Each problem has a reference solution written here in Python. The expected output of every test is produced by RUNNING
that solution, so the expected answers cannot contain a typing mistake. Re-run this script after editing a problem:
    python3 tools/build_coding_seed.py
"""
import json
import os
import random
import subprocess
import sys
import tempfile

random.seed(2026)
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT_DIR = os.path.join(ROOT, "backend/src/main/resources/seed")


def ints(n, lo, hi):
    return [random.randint(lo, hi) for _ in range(n)]


def arr_case(a, *extra):
    return f"{len(a)}\n{' '.join(map(str, a))}\n" + "".join(f"{e}\n" for e in extra)


P = []


def problem(title, tag, level, statement, ref=None, samples=(), hidden=(), pack="starter", fn=None, check=None):
    P.append(dict(title=title, tag=tag, difficulty=level, statement=statement.strip(), ref=ref, samples=list(samples), hidden=list(hidden),
                  pack=pack, fn=fn, check=check))


problem("Sum of Two Numbers", "Basics", "EASY",
        "Read two integers and print their sum.\n\n**Input:** one line with two integers `a` and `b`.\n\n**Output:** the sum `a + b`.",
        "a,b=map(int,input().split())\nprint(a+b)",
        ["3 4\n"], ["0 0\n", "-5 5\n", "1000000000 1000000000\n", "-7 -8\n", "123456 654321\n"])

problem("Even or Odd", "Basics", "EASY",
        "Print `Even` if the number is even, otherwise `Odd`.\n\n**Input:** one integer `n`.\n\n**Output:** `Even` or `Odd`.",
        "n=int(input())\nprint('Even' if n%2==0 else 'Odd')",
        ["10\n", "7\n"], ["0\n", "-3\n", "-4\n", "99999\n", "1000000\n"])

problem("Factorial", "Loops", "EASY",
        "Print the factorial of `n`.\n\n**Input:** one integer `n` (0 <= n <= 20).\n\n**Output:** `n!` (0! = 1). Use a 64-bit type in C, C++ and Java.",
        "import math\nprint(math.factorial(int(input())))",
        ["5\n"], ["0\n", "1\n", "10\n", "15\n", "20\n"])

problem("Fibonacci Number", "Loops", "EASY",
        "The Fibonacci sequence is F(0)=0, F(1)=1, F(n)=F(n-1)+F(n-2).\n\n**Input:** one integer `n` (0 <= n <= 40).\n\n**Output:** `F(n)`.",
        "n=int(input())\na,b=0,1\nfor _ in range(n):\n    a,b=b,a+b\nprint(a)",
        ["7\n"], ["0\n", "1\n", "2\n", "20\n", "40\n"])

problem("Prime Check", "Loops", "EASY",
        "**Input:** one integer `n` (1 <= n <= 1000000).\n\n**Output:** `Prime` if `n` is a prime number, otherwise `Not prime`. (1 is not prime.)",
        "n=int(input())\nok=n>1 and all(n%i for i in range(2,int(n**0.5)+1))\nprint('Prime' if ok else 'Not prime')",
        ["13\n", "15\n"], ["1\n", "2\n", "97\n", "999983\n", "1000000\n", "49\n"])

problem("Reverse a String", "Strings", "EASY",
        "**Input:** one line of text (letters, digits and spaces, up to 200 characters).\n\n**Output:** the text reversed.",
        "print(input()[::-1])",
        ["hello\n"], ["a\n", "JMIT College\n", "racecar\n", "12345 67890\n", "The quick brown fox\n"])

problem("Palindrome Check", "Strings", "EASY",
        "**Input:** one word of lowercase letters.\n\n**Output:** `Yes` if it reads the same backwards, otherwise `No`.",
        "s=input().strip()\nprint('Yes' if s==s[::-1] else 'No')",
        ["madam\n", "hello\n"], ["a\n", "abba\n", "abcba\n", "abca\n", "level\n"])

problem("Count Vowels", "Strings", "EASY",
        "**Input:** one line of text.\n\n**Output:** the number of vowels (a, e, i, o, u, in either case).",
        "print(sum(c in 'aeiouAEIOU' for c in input()))",
        ["Programming\n"], ["rhythm\n", "AEIOU aeiou\n", "Bachelor of Computer Applications\n", "xyz\n", "Education\n"])

problem("Sum of Digits", "Loops", "EASY",
        "**Input:** one non-negative integer `n` (up to 10^18).\n\n**Output:** the sum of its digits.",
        "print(sum(map(int,input().strip())))",
        ["1234\n"], ["0\n", "9\n", "100000\n", "999999999999999999\n", "4071985\n"])

problem("Greatest Common Divisor", "Maths", "EASY",
        "**Input:** two positive integers `a` and `b` on one line (up to 10^9).\n\n**Output:** their greatest common divisor.",
        "import math\na,b=map(int,input().split())\nprint(math.gcd(a,b))",
        ["12 18\n"], ["7 13\n", "100 25\n", "1 1\n", "1000000000 500000000\n", "270 192\n"])

problem("Armstrong Number", "Maths", "EASY",
        "An Armstrong number equals the sum of its digits each raised to the power of the number of digits (153 = 1^3 + 5^3 + 3^3).\n\n**Input:** one positive integer `n`.\n\n**Output:** `Yes` or `No`.",
        "s=input().strip()\nprint('Yes' if sum(int(c)**len(s) for c in s)==int(s) else 'No')",
        ["153\n", "123\n"], ["1\n", "9\n", "10\n", "370\n", "9474\n", "9475\n"])

problem("Binary of a Number", "Maths", "EASY",
        "**Input:** one non-negative integer `n` (up to 10^9).\n\n**Output:** `n` written in binary, without leading zeros (`0` for zero).",
        "print(bin(int(input()))[2:])",
        ["10\n"], ["0\n", "1\n", "255\n", "1024\n", "1000000000\n"])

problem("Right Triangle of Stars", "Patterns", "EASY",
        "**Input:** one integer `n` (1 <= n <= 30).\n\n**Output:** `n` lines; line `i` has `i` stars (`*`).",
        "n=int(input())\nfor i in range(1,n+1): print('*'*i)",
        ["3\n"], ["1\n", "5\n", "10\n", "30\n"])

problem("Count Words", "Strings", "EASY",
        "**Input:** one line of text; words are separated by one or more spaces.\n\n**Output:** the number of words.",
        "print(len(input().split()))",
        ["I love coding\n"], ["hello\n", "  spaced   out   words  \n", "a b c d e f g h i j\n", "one\n"])

problem("Maximum in an Array", "Arrays", "EASY",
        "**Input:** first line `n` (1 <= n <= 1000); second line `n` integers.\n\n**Output:** the largest value.",
        "input()\nprint(max(map(int,input().split())))",
        ["5\n3 9 2 7 4\n"], ["1\n-5\n", "4\n-1 -2 -3 -4\n", arr_case(ints(50, -1000, 1000)), arr_case(ints(1000, -10**6, 10**6)), "3\n7 7 7\n"])

problem("Linear Search", "Arrays", "EASY",
        "**Input:** first line `n`; second line `n` integers; third line the value `x` to find.\n\n**Output:** the 0-based index of the first occurrence of `x`, or `-1` if it is not present.",
        "input()\na=list(map(int,input().split()))\nx=int(input())\nprint(a.index(x) if x in a else -1)",
        ["5\n4 8 15 16 23\n15\n"], ["1\n5\n5\n", "1\n5\n6\n", "6\n2 4 2 4 2 4\n4\n", arr_case(ints(30, 0, 20), 99), "4\n9 8 7 6\n6\n"])

problem("Sort an Array", "Arrays", "EASY",
        "**Input:** first line `n` (1 <= n <= 1000); second line `n` integers.\n\n**Output:** the integers in increasing order, separated by single spaces.",
        "input()\nprint(*sorted(map(int,input().split())))",
        ["5\n5 2 9 1 3\n"], ["1\n42\n", "4\n3 3 3 3\n", arr_case(ints(40, -100, 100)), arr_case(ints(500, -10**9, 10**9)), "5\n5 4 3 2 1\n"])

problem("Second Largest", "Arrays", "MEDIUM",
        "**Input:** first line `n`; second line `n` integers.\n\n**Output:** the second largest **distinct** value, or `-1` if there is only one distinct value.",
        "input()\ns=sorted(set(map(int,input().split())))\nprint(s[-2] if len(s)>1 else -1)",
        ["5\n4 9 9 2 7\n"], ["1\n5\n", "3\n6 6 6\n", "2\n1 2\n", arr_case(ints(60, -50, 50)), "4\n-1 -5 -1 -9\n"])

problem("Two Numbers with a Given Sum", "Arrays", "MEDIUM",
        "**Input:** first line `n` (2 <= n <= 1000); second line `n` integers; third line the target `t`.\n\n**Output:** `Yes` if two **different positions** hold numbers adding up to `t`, otherwise `No`.",
        "input()\na=list(map(int,input().split()))\nt=int(input())\nprint('Yes' if any(a[i]+a[j]==t for i in range(len(a)) for j in range(i+1,len(a))) else 'No')",
        ["5\n2 7 11 15 3\n9\n"], ["2\n5 5\n10\n", "2\n5 6\n10\n", "3\n1 2 3\n6\n", arr_case(ints(300, 0, 10**6), 1999999), "4\n-3 4 3 90\n0\n"])

problem("Anagram Check", "Strings", "MEDIUM",
        "Two words are anagrams if one can be rearranged into the other.\n\n**Input:** two lines, one lowercase word each.\n\n**Output:** `Yes` or `No`.",
        "a=input().strip();b=input().strip()\nprint('Yes' if sorted(a)==sorted(b) else 'No')",
        ["listen\nsilent\n", "apple\npaper\n"], ["a\na\n", "a\nb\n", "abc\nabcd\n", "triangle\nintegral\n", "aabbcc\nabcabc\n"])

problem("Balanced Brackets", "Strings", "MEDIUM",
        "**Input:** one line made only of the characters `(`, `)`, `[`, `]`, `{`, `}`.\n\n**Output:** `Yes` if every bracket is closed by the matching kind in the correct order, otherwise `No`.",
        "s=input().strip()\nst=[];m={')':'(',']':'[','}':'{'}\nok=True\nfor c in s:\n    if c in '([{': st.append(c)\n    elif not st or st.pop()!=m[c]: ok=False;break\nprint('Yes' if ok and not st else 'No')",
        ["{[()]}\n", "([)]\n"], ["()\n", "(\n", ")(\n", "((()))\n", "{[}]\n", "[](){}\n"])

problem("Maximum Subarray Sum", "Arrays", "MEDIUM",
        "**Input:** first line `n` (1 <= n <= 1000); second line `n` integers (may be negative).\n\n**Output:** the largest sum of a non-empty block of consecutive numbers.",
        "input()\na=list(map(int,input().split()))\nbest=cur=a[0]\nfor x in a[1:]:\n    cur=max(x,cur+x);best=max(best,cur)\nprint(best)",
        ["8\n-2 1 -3 4 -1 2 1 -5\n"], ["1\n-4\n", "3\n-1 -2 -3\n", "4\n1 2 3 4\n", arr_case(ints(200, -100, 100)), arr_case(ints(1000, -1000, 1000))])


sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import coding_btech  # noqa: E402
coding_btech.register(problem)


def run_ref(src, stdin):
    with tempfile.NamedTemporaryFile("w", suffix=".py", delete=False) as f:
        f.write(src)
    try:
        r = subprocess.run([sys.executable, f.name], input=stdin, capture_output=True, text=True, timeout=10)
    finally:
        os.unlink(f.name)
    if r.returncode != 0:
        raise SystemExit(f"Reference solution failed:\n{src}\n{r.stderr}")
    return r.stdout.strip()


# problems whose big hidden cases need a little more time than the default 2 seconds (slow languages included)
LIMITS = {"Count the Primes": 4, "Longest Increasing Subsequence": 3, "Count the Islands": 3, "Two Sum: Find the Pair": 3}


def expected_for(p, text):
    return p["fn"](text).strip() if p["fn"] else run_ref(p["ref"], text)


def cross_check(p):
    """Random small inputs: the reference must agree with an independent brute-force method."""
    gen, brute = p["check"]
    if brute is None:
        brute = lambda s: s and None
        return
    for _ in range(200):
        text = gen()
        a, b = p["fn"](text).strip(), brute(text).strip()
        if a != b:
            raise SystemExit(f"Reference and brute force disagree on {p['title']!r}\n{text}\nreference={a!r} brute={b!r}")


def main():
    packs = {}
    for p in P:
        if p["check"]:
            cross_check(p)
        tests = [{"input": s, "expected": expected_for(p, s), "hidden": False} for s in p["samples"]]
        tests += [{"input": h, "expected": expected_for(p, h), "hidden": True} for h in p["hidden"]]
        for t in tests:
            assert t["expected"] != "", (p["title"], "empty expected output")
            # MySQL TEXT columns hold 64 KB; keep every stored input and output well under that
            assert len(t["input"]) < 60000 and len(t["expected"]) < 60000, (p["title"], "test case too large for a TEXT column")
        item = {"title": p["title"], "tag": p["tag"], "difficulty": p["difficulty"], "statement": p["statement"], "tests": tests}
        if p["title"] in LIMITS:
            item["timeLimitSeconds"] = LIMITS[p["title"]]
        packs.setdefault(p["pack"], []).append(item)
    for name, items in packs.items():
        path = os.path.join(OUT_DIR, f"coding-{name}.json")
        with open(path, "w") as f:
            json.dump(items, f, indent=1)
        print(f"{name}: {len(items)} problems, {sum(len(i['tests']) for i in items)} test cases -> {path}")


if __name__ == "__main__":
    main()
