"""
The B.Tech / company-round pack of coding problems. Every problem here is original (classic algorithm ideas, our own
wording and input formats). Each has a reference function `fn(input_text) -> output_text`; the expected output of every
test comes from it. Trickier problems also have an independent brute-force function and a random generator, and the
build fails if the two ever disagree.
"""
import math
import random
from itertools import combinations

R = random.Random(7)


def toks(s):
    return s.split()


def ints_of(s):
    return list(map(int, s.split()))


def arr(a, *extra):
    return f"{len(a)}\n{' '.join(map(str, a))}\n" + "".join(f"{e}\n" for e in extra)


def rnd(n, lo, hi):
    return [R.randint(lo, hi) for _ in range(n)]


def words(n, k=6, alpha="abc"):
    return ["".join(R.choice(alpha) for _ in range(R.randint(1, k))) for _ in range(n)]


def grid_text(r, c, p=0.4):
    return f"{r} {c}\n" + "\n".join("".join("1" if R.random() < p else "0" for _ in range(c)) for _ in range(r)) + "\n"


# ----------------------------------------------------------------------------------------------- reference functions
def two_sum(s):
    v = ints_of(s); n = v[0]; a = v[1:1 + n]; t = v[1 + n]
    for i in range(n):
        for j in range(i + 1, n):
            if a[i] + a[j] == t:
                return f"{i} {j}"
    return "-1"


def dup(s):
    v = ints_of(s); a = v[1:1 + v[0]]
    return "Yes" if len(set(a)) < len(a) else "No"


def profit(s):
    v = ints_of(s); a = v[1:1 + v[0]]
    best, low = 0, a[0]
    for x in a:
        low = min(low, x); best = max(best, x - low)
    return str(best)


def zeroes(s):
    v = ints_of(s); a = v[1:1 + v[0]]
    return " ".join(map(str, [x for x in a if x != 0] + [0] * a.count(0)))


def rotate(s):
    v = ints_of(s); n = v[0]; a = v[1:1 + n]; k = v[1 + n] % n
    return " ".join(map(str, a[n - k:] + a[:n - k]))


def others(s):
    v = ints_of(s); n = v[0]; a = v[1:1 + n]
    return " ".join(str(math.prod(a[:i] + a[i + 1:])) for i in range(n))


def uniq_sub(s):
    s = s.strip(); best = 0; seen = {}; lo = 0
    for i, c in enumerate(s):
        if c in seen and seen[c] >= lo:
            lo = seen[c] + 1
        seen[c] = i; best = max(best, i - lo + 1)
    return str(best)


def uniq_sub_brute(s):
    s = s.strip(); best = 0
    for i in range(len(s)):
        for j in range(i, len(s)):
            if len(set(s[i:j + 1])) == j - i + 1:
                best = max(best, j - i + 1)
    return str(best)


def prefix(s):
    w = s.split()[1:]
    p = w[0]
    for x in w[1:]:
        while not x.startswith(p):
            p = p[:-1]
    return p or "NONE"


def first_unique(s):
    s = s.strip()
    for i, c in enumerate(s):
        if s.count(c) == 1:
            return str(i)
    return "-1"


def lower_bound(s):
    v = ints_of(s); n = v[0]; a = v[1:1 + n]; x = v[1 + n]
    lo, hi = 0, n
    while lo < hi:
        m = (lo + hi) // 2
        if a[m] < x: lo = m + 1
        else: hi = m
    return str(lo)


def lower_bound_brute(s):
    v = ints_of(s); n = v[0]; a = v[1:1 + n]; x = v[1 + n]
    return str(next((i for i in range(n) if a[i] >= x), n))


def isqrt(s):
    return str(math.isqrt(int(s)))


def stairs(s):
    n = int(s); a, b = 1, 1
    for _ in range(n): a, b = b, a + b
    return str(a)


def coins(s):
    v = ints_of(s); n = v[0]; c = v[1:1 + n]; amt = v[1 + n]
    INF = 10 ** 9; dp = [0] + [INF] * amt
    for x in range(1, amt + 1):
        for k in c:
            if k <= x: dp[x] = min(dp[x], dp[x - k] + 1)
    return str(dp[amt] if dp[amt] < INF else -1)


def coins_brute(s):
    v = ints_of(s); n = v[0]; c = v[1:1 + n]; amt = v[1 + n]
    best = [10 ** 9]
    def go(rem, used):
        if used >= best[0]: return
        if rem == 0: best[0] = used; return
        for k in c:
            if k <= rem: go(rem - k, used + 1)
    go(amt, 0)
    return str(best[0] if best[0] < 10 ** 9 else -1)


def robber(s):
    v = ints_of(s); a = v[1:1 + v[0]]; take, skip = 0, 0
    for x in a: take, skip = skip + x, max(take, skip)
    return str(max(take, skip))


def robber_brute(s):
    v = ints_of(s); a = v[1:1 + v[0]]; n = len(a); best = 0
    for mask in range(1 << n):
        if mask & (mask >> 1): continue
        best = max(best, sum(a[i] for i in range(n) if mask >> i & 1))
    return str(best)


def lis(s):
    v = ints_of(s); a = v[1:1 + v[0]]; dp = [1] * len(a)
    for i in range(len(a)):
        for j in range(i):
            if a[j] < a[i]: dp[i] = max(dp[i], dp[j] + 1)
    return str(max(dp))


def lis_brute(s):
    v = ints_of(s); a = v[1:1 + v[0]]; best = 1
    for mask in range(1, 1 << len(a)):
        sub = [a[i] for i in range(len(a)) if mask >> i & 1]
        if all(sub[i] < sub[i + 1] for i in range(len(sub) - 1)): best = max(best, len(sub))
    return str(best)


def knap(s):
    v = ints_of(s); n, W = v[0], v[1]; items = [(v[2 + 2 * i], v[3 + 2 * i]) for i in range(n)]
    dp = [0] * (W + 1)
    for w, val in items:
        for c in range(W, w - 1, -1): dp[c] = max(dp[c], dp[c - w] + val)
    return str(dp[W])


def knap_brute(s):
    v = ints_of(s); n, W = v[0], v[1]; items = [(v[2 + 2 * i], v[3 + 2 * i]) for i in range(n)]; best = 0
    for mask in range(1 << n):
        w = sum(items[i][0] for i in range(n) if mask >> i & 1)
        if w <= W: best = max(best, sum(items[i][1] for i in range(n) if mask >> i & 1))
    return str(best)


def paths(s):
    lines = s.split("\n"); r, c = map(int, lines[0].split()); g = lines[1:1 + r]
    dp = [[0] * c for _ in range(r)]
    for i in range(r):
        for j in range(c):
            if g[i][j] == "#": continue
            if i == 0 and j == 0: dp[i][j] = 1
            else: dp[i][j] = (dp[i - 1][j] if i else 0) + (dp[i][j - 1] if j else 0)
    return str(dp[r - 1][c - 1])


def paths_brute(s):
    lines = s.split("\n"); r, c = map(int, lines[0].split()); g = lines[1:1 + r]
    def go(i, j):
        if i >= r or j >= c or g[i][j] == "#": return 0
        if i == r - 1 and j == c - 1: return 1
        return go(i + 1, j) + go(i, j + 1)
    return str(go(0, 0))


def edit(s):
    a, b = s.split("\n")[:2]
    dp = list(range(len(b) + 1))
    for i in range(1, len(a) + 1):
        prev, dp[0] = dp[0], i
        for j in range(1, len(b) + 1):
            cur = dp[j]
            dp[j] = min(dp[j] + 1, dp[j - 1] + 1, prev + (a[i - 1] != b[j - 1]))
            prev = cur
    return str(dp[len(b)])


def edit_brute(s):
    a, b = s.split("\n")[:2]
    from functools import lru_cache
    @lru_cache(None)
    def go(i, j):
        if i == len(a): return len(b) - j
        if j == len(b): return len(a) - i
        if a[i] == b[j]: return go(i + 1, j + 1)
        return 1 + min(go(i + 1, j), go(i, j + 1), go(i + 1, j + 1))
    return str(go(0, 0))


def merge(s):
    v = ints_of(s); n = v[0]; iv = sorted((v[1 + 2 * i], v[2 + 2 * i]) for i in range(n)); out = [list(iv[0])]
    for l, r in iv[1:]:
        if l <= out[-1][1]: out[-1][1] = max(out[-1][1], r)
        else: out.append([l, r])
    return "\n".join(f"{l} {r}" for l, r in out)


def merge_brute(s):
    v = ints_of(s); n = v[0]; iv = [(v[1 + 2 * i], v[2 + 2 * i]) for i in range(n)]
    pts = set()
    for l, r in iv: pts.update(range(l * 2, r * 2 + 1))      # doubled so that touching intervals share a point
    pts = sorted(pts); out = []; i = 0
    while i < len(pts):
        j = i
        while j + 1 < len(pts) and pts[j + 1] == pts[j] + 1: j += 1
        out.append((pts[i] // 2, pts[j] // 2)); i = j + 1
    return "\n".join(f"{l} {r}" for l, r in out)


def majority(s):
    v = ints_of(s); a = v[1:1 + v[0]]
    for x in set(a):
        if a.count(x) * 2 > len(a): return str(x)
    return "-1"


def missing(s):
    v = ints_of(s); n = v[0]; return str(n * (n + 1) // 2 - sum(v[1:1 + n]))


def single(s):
    v = ints_of(s); x = 0
    for y in v[1:1 + v[0]]: x ^= y
    return str(x)


def pow2(s):
    n = int(s); return "Yes" if n > 0 and n & (n - 1) == 0 else "No"


def spiral(s):
    v = ints_of(s); r, c = v[0], v[1]; m = [v[2 + i * c:2 + (i + 1) * c] for i in range(r)]; out = []
    top, bot, left, right = 0, r - 1, 0, c - 1
    while top <= bot and left <= right:
        out += m[top][left:right + 1]; top += 1
        out += [m[i][right] for i in range(top, bot + 1)]; right -= 1
        if top <= bot: out += m[bot][left:right + 1][::-1]; bot -= 1
        if left <= right: out += [m[i][left] for i in range(bot, top - 1, -1)]; left += 1
    return " ".join(map(str, out))


def spiral_brute(s):
    v = ints_of(s); r, c = v[0], v[1]; m = [v[2 + i * c:2 + (i + 1) * c] for i in range(r)]
    seen = [[False] * c for _ in range(r)]; out = []; i = j = d = 0; dirs = [(0, 1), (1, 0), (0, -1), (-1, 0)]
    for _ in range(r * c):
        out.append(m[i][j]); seen[i][j] = True
        ni, nj = i + dirs[d][0], j + dirs[d][1]
        if not (0 <= ni < r and 0 <= nj < c and not seen[ni][nj]):
            d = (d + 1) % 4; ni, nj = i + dirs[d][0], j + dirs[d][1]
        i, j = ni, nj
    return " ".join(map(str, out))


def rot90(s):
    v = ints_of(s); n = v[0]; m = [v[1 + i * n:1 + (i + 1) * n] for i in range(n)]
    return "\n".join(" ".join(str(m[n - 1 - j][i]) for j in range(n)) for i in range(n))


def pascal(s):
    n = int(s); return " ".join(str(math.comb(n, k)) for k in range(n + 1))


def islands(s):
    lines = s.split("\n"); r, c = map(int, lines[0].split()); g = [list(x) for x in lines[1:1 + r]]; cnt = 0
    for i in range(r):
        for j in range(c):
            if g[i][j] == "1":
                cnt += 1; st = [(i, j)]; g[i][j] = "0"
                while st:
                    x, y = st.pop()
                    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                        a, b = x + dx, y + dy
                        if 0 <= a < r and 0 <= b < c and g[a][b] == "1": g[a][b] = "0"; st.append((a, b))
    return str(cnt)


def islands_brute(s):
    lines = s.split("\n"); r, c = map(int, lines[0].split()); g = lines[1:1 + r]
    parent = {}
    def find(x):
        while parent[x] != x: parent[x] = parent[parent[x]]; x = parent[x]
        return x
    for i in range(r):
        for j in range(c):
            if g[i][j] == "1": parent[(i, j)] = (i, j)
    for (i, j) in list(parent):
        for d in ((i + 1, j), (i, j + 1)):
            if d in parent: parent[find((i, j))] = find(d)
    return str(len({find(x) for x in parent}))


def next_greater(s):
    v = ints_of(s); a = v[1:1 + v[0]]; out = [-1] * len(a); st = []
    for i, x in enumerate(a):
        while st and a[st[-1]] < x: out[st.pop()] = x
        st.append(i)
    return " ".join(map(str, out))


def next_greater_brute(s):
    v = ints_of(s); a = v[1:1 + v[0]]
    return " ".join(str(next((y for y in a[i + 1:] if y > a[i]), -1)) for i in range(len(a)))


def warmer(s):
    v = ints_of(s); a = v[1:1 + v[0]]; out = [0] * len(a); st = []
    for i, x in enumerate(a):
        while st and a[st[-1]] < x: j = st.pop(); out[j] = i - j
        st.append(i)
    return " ".join(map(str, out))


def warmer_brute(s):
    v = ints_of(s); a = v[1:1 + v[0]]
    return " ".join(str(next((j - i for j in range(i + 1, len(a)) if a[j] > a[i]), 0)) for i in range(len(a)))


def sub_k(s):
    v = ints_of(s); n = v[0]; a = v[1:1 + n]; k = v[1 + n]; cnt = {0: 1}; pre = 0; ans = 0
    for x in a:
        pre += x; ans += cnt.get(pre - k, 0); cnt[pre] = cnt.get(pre, 0) + 1
    return str(ans)


def sub_k_brute(s):
    v = ints_of(s); n = v[0]; a = v[1:1 + n]; k = v[1 + n]
    return str(sum(1 for i in range(n) for j in range(i, n) if sum(a[i:j + 1]) == k))


def kth(s):
    v = ints_of(s); n = v[0]; return str(sorted(v[1:1 + n], reverse=True)[v[1 + n] - 1])


def max_prod(s):
    v = ints_of(s); a = v[1:1 + v[0]]; hi = lo = best = a[0]
    for x in a[1:]:
        hi, lo = max(x, hi * x, lo * x), min(x, hi * x, lo * x); best = max(best, hi)
    return str(best)


def max_prod_brute(s):
    v = ints_of(s); a = v[1:1 + v[0]]
    return str(max(math.prod(a[i:j + 1]) for i in range(len(a)) for j in range(i, len(a))))


def rain(s):
    v = ints_of(s); h = v[1:1 + v[0]]; l, r = 0, len(h) - 1; lm = rm = tot = 0
    while l < r:
        if h[l] < h[r]: lm = max(lm, h[l]); tot += lm - h[l]; l += 1
        else: rm = max(rm, h[r]); tot += rm - h[r]; r -= 1
    return str(tot)


def rain_brute(s):
    v = ints_of(s); h = v[1:1 + v[0]]
    return str(sum(max(0, min(max(h[:i + 1]), max(h[i:])) - h[i]) for i in range(len(h))))


def pal_len(s):
    s = s.strip(); best = 1
    for c in range(len(s)):
        for l, r in ((c, c), (c, c + 1)):
            while l >= 0 and r < len(s) and s[l] == s[r]: l -= 1; r += 1
            best = max(best, r - l - 1)
    return str(best)


def pal_len_brute(s):
    s = s.strip()
    return str(max(j - i for i in range(len(s)) for j in range(i + 1, len(s) + 1) if s[i:j] == s[i:j][::-1]))


def primes(s):
    n = int(s)
    if n < 3: return "0"
    sv = bytearray([1]) * n; sv[0:2] = b"\x00\x00"
    for i in range(2, int(n ** 0.5) + 1):
        if sv[i]: sv[i * i::i] = bytearray(len(sv[i * i::i]))
    return str(sum(sv))


def primes_brute(s):
    n = int(s)
    return str(sum(1 for x in range(2, n) if all(x % d for d in range(2, int(x ** 0.5) + 1))))


def jump(s):
    v = ints_of(s); a = v[1:1 + v[0]]; far = 0
    for i, x in enumerate(a):
        if i > far: return "No"
        far = max(far, i + x)
    return "Yes"


def jump_brute(s):
    v = ints_of(s); a = v[1:1 + v[0]]; seen = {0}; st = [0]
    while st:
        i = st.pop()
        for j in range(i + 1, min(len(a), i + a[i] + 1)):
            if j not in seen: seen.add(j); st.append(j)
    return "Yes" if len(a) - 1 in seen else "No"


def rev_words(s):
    return " ".join(s.split()[::-1])


def roman(s):
    val = dict(I=1, V=5, X=10, L=50, C=100, D=500, M=1000); t = s.strip(); tot = 0
    for i, c in enumerate(t):
        tot += -val[c] if i + 1 < len(t) and val[c] < val[t[i + 1]] else val[c]
    return str(tot)


def rle(s):
    s = s.strip(); out = []; i = 0
    while i < len(s):
        j = i
        while j < len(s) and s[j] == s[i]: j += 1
        out.append(f"{s[i]}{j - i}"); i = j
    return "".join(out)


def leap(s):
    y = int(s); return "Yes" if (y % 4 == 0 and y % 100 != 0) or y % 400 == 0 else "No"


def rev_num(s):
    n = int(s); sign = -1 if n < 0 else 1; return str(sign * int(str(abs(n))[::-1]))


def count_digits(s):
    return str(len(str(abs(int(s)))))


# ----------------------------------------------------------------------------------------------- random generators
def g_arr(n_hi=8, lo=-5, hi=9):
    return lambda: arr(rnd(R.randint(1, n_hi), lo, hi))


def g_arr_extra(extra_fn, n_hi=8, lo=-5, hi=9, n_lo=1):
    def g():
        a = rnd(R.randint(n_lo, n_hi), lo, hi)
        return arr(a, extra_fn(a))
    return g


def g_intervals():
    def g():
        n = R.randint(1, 6); return f"{n}\n" + "\n".join(f"{(l := R.randint(0, 12))} {l + R.randint(0, 5)}" for _ in range(n)) + "\n"
    return g


def g_matrix():
    def g():
        r, c = R.randint(1, 5), R.randint(1, 5); return f"{r} {c}\n" + " ".join(str(R.randint(1, 50)) for _ in range(r * c)) + "\n"
    return g


def g_knap():
    def g():
        n = R.randint(1, 6); return f"{n} {R.randint(1, 15)}\n" + "\n".join(f"{R.randint(1, 8)} {R.randint(1, 20)}" for _ in range(n)) + "\n"
    return g


def g_paths():
    def g():
        r, c = R.randint(1, 5), R.randint(1, 5); rows = ["".join("#" if R.random() < 0.2 else "." for _ in range(c)) for _ in range(r)]
        rows[0] = "." + rows[0][1:]; rows[-1] = rows[-1][:-1] + "."
        return f"{r} {c}\n" + "\n".join(rows) + "\n"
    return g


def g_coins():
    def g():
        n = R.randint(1, 4); c = [R.randint(1, 7) for _ in range(n)]; return arr(c, R.randint(0, 25))
    return g


def g_words2():
    return lambda: "".join(R.choice("abc") for _ in range(R.randint(1, 7))) + "\n" + "".join(R.choice("abc") for _ in range(R.randint(1, 7))) + "\n"


def g_str(alpha="abc", hi=10):
    return lambda: "".join(R.choice(alpha) for _ in range(R.randint(1, hi))) + "\n"


# ----------------------------------------------------------------------------------------------- the problems
def register(problem):
    P = lambda *a, **k: problem(*a, pack="btech", **k)

    P("Two Sum: Find the Pair", "Hashing", "EASY",
      "Given a list of numbers and a target, find two **different positions** whose values add up to the target.\n\n**Input:** `n`, then `n` integers, then the target `t` (2 <= n <= 2000).\n\n**Output:** the two positions `i j` (0-based, `i < j`). If several pairs work, print the one with the smallest `i`, then the smallest `j`. Print `-1` if there is no pair.\n\nAim for one pass with a hash map (O(n)).",
      fn=two_sum, samples=["4\n2 7 11 15\n9\n"],
      hidden=["2\n3 3\n6\n", "3\n1 2 3\n10\n", "5\n3 2 4 3 6\n6\n", arr(rnd(300, -1000, 1000), 17), arr(rnd(2000, -10**6, 10**6), 12345), "4\n-3 4 3 90\n0\n"],
      check=(g_arr_extra(lambda a: R.randint(-6, 15), n_hi=8, n_lo=2), two_sum))
    P("Contains Duplicate", "Hashing", "EASY",
      "**Input:** `n` (1 <= n <= 100000), then `n` integers.\n\n**Output:** `Yes` if any value appears at least twice, otherwise `No`.",
      fn=dup, samples=["4\n1 2 3 1\n", "3\n1 2 3\n"],
      hidden=["1\n5\n", "2\n7 7\n", arr(list(range(9000))), arr(list(range(9000)) + [8999]), arr(rnd(1000, -10**9, 10**9))])
    P("Best Day to Trade", "Arrays", "EASY",
      "Prices of a share over `n` days are given. Buy on one day and sell on a **later** day to earn the most profit.\n\n**Input:** `n` (1 <= n <= 100000), then `n` prices.\n\n**Output:** the maximum profit, or `0` if no profit is possible.",
      fn=profit, samples=["6\n7 1 5 3 6 4\n"],
      hidden=["5\n7 6 4 3 1\n", "1\n10\n", "2\n1 100\n", arr(rnd(5000, 1, 10**6)), arr(sorted(rnd(1000, 1, 10**5), reverse=True))],
      check=(g_arr(8, 1, 20), profit_brute := (lambda s: (lambda v: str(max([0] + [v[1 + j] - v[1 + i] for i in range(v[0]) for j in range(i + 1, v[0])])))(ints_of(s)))))
    P("Move Zeroes to the End", "Arrays", "EASY",
      "Move every `0` to the end while keeping the order of the other numbers.\n\n**Input:** `n`, then `n` integers.\n\n**Output:** the new list, separated by spaces.",
      fn=zeroes, samples=["6\n0 1 0 3 12 0\n"], hidden=["1\n0\n", "3\n0 0 0\n", "4\n1 2 3 4\n", arr(rnd(500, -3, 3)), "5\n4 0 5 0 6\n"])
    P("Rotate Array to the Right", "Arrays", "MEDIUM",
      "Rotate the list to the right by `k` places.\n\n**Input:** `n` (1 <= n <= 100000), then `n` integers, then `k` (0 <= k <= 10^9).\n\n**Output:** the rotated list. Example: `1 2 3 4 5` rotated by 2 is `4 5 1 2 3`.",
      fn=rotate, samples=["5\n1 2 3 4 5\n2\n"],
      hidden=["1\n9\n100\n", "4\n1 2 3 4\n0\n", "4\n1 2 3 4\n4\n", "4\n1 2 3 4\n1000000001\n", arr(rnd(3000, -100, 100), 7777)],
      check=(g_arr_extra(lambda a: R.randint(0, 20)), lambda s: (lambda v: " ".join(map(str, [v[1:1 + v[0]][(i - v[1 + v[0]]) % v[0]] for i in range(v[0])])))(ints_of(s))))
    P("Product of All Others", "Arrays", "MEDIUM",
      "For each position print the product of **all the other** numbers. Do it without dividing (the list can contain zeros).\n\n**Input:** `n` (2 <= n <= 15), then `n` integers with absolute value at most 10.\n\n**Output:** `n` numbers separated by spaces.",
      fn=others, samples=["4\n1 2 3 4\n"], hidden=["3\n0 2 3\n", "3\n0 0 3\n", "2\n5 -4\n", arr(rnd(15, -10, 10)), arr([10] * 15), "5\n-1 1 -1 1 -1\n"])
    P("Longest Substring Without Repeats", "Strings", "MEDIUM",
      "**Input:** one line of letters and digits (length 1 to 100000).\n\n**Output:** the length of the longest block of consecutive characters in which no character repeats.",
      fn=uniq_sub, samples=["abcabcbb\n", "bbbbb\n"],
      hidden=["a\n", "pwwkew\n", "abba\n", "dvdf\n", "".join(R.choice("abcdefghijklmnopqrstuvwxyz0123456789") for _ in range(5000)) + "\n", "ab" * 3000 + "\n"],
      check=(g_str("abc", 12), uniq_sub_brute))
    P("Longest Common Prefix", "Strings", "EASY",
      "**Input:** `n` (1 <= n <= 100), then `n` lowercase words (one per line or space separated).\n\n**Output:** the longest prefix shared by all the words, or `NONE` if there is none.",
      fn=prefix, samples=["3\nflower\nflow\nflight\n", "2\ndog\nracecar\n"], hidden=["1\nalone\n", "3\nsame\nsame\nsame\n", "2\nab\nabc\n", "4\ninterview\ninternet\ninterval\ninternal\n"])
    P("First Non-Repeating Character", "Strings", "EASY",
      "**Input:** one lowercase word.\n\n**Output:** the 0-based index of the first character that appears exactly once, or `-1`.",
      fn=first_unique, samples=["leetcode\n", "aabb\n"], hidden=["z\n", "loveleetcode\n", "abcabc\n", "aabbcd\n", "".join(R.choice("abcdefghij") for _ in range(20000)) + "\n"])
    P("First Position Not Less Than X", "Binary Search", "MEDIUM",
      "In a sorted list (smallest first) find the first position whose value is **at least** `x`. If every value is smaller, the answer is `n`.\n\n**Input:** `n` (1 <= n <= 200000), then `n` sorted integers, then `x`.\n\n**Output:** the 0-based position. Aim for O(log n).",
      fn=lower_bound, samples=["5\n1 3 5 7 9\n6\n"],
      hidden=["3\n1 2 3\n0\n", "3\n1 2 3\n4\n", "5\n2 2 2 2 2\n2\n", arr(sorted(rnd(5000, -10**9, 10**9)), 5), arr(sorted(rnd(1000, 0, 50)), 25)],
      check=(lambda: arr(sorted(rnd(R.randint(1, 9), -5, 9)), R.randint(-6, 10)), lower_bound_brute))
    P("Integer Square Root", "Binary Search", "EASY",
      "**Input:** one integer `n` (0 <= n <= 10^18).\n\n**Output:** the largest integer `r` with `r * r <= n`. (Use 64-bit integers, and be careful with overflow when squaring.)",
      fn=isqrt, samples=["16\n", "17\n"], hidden=["0\n", "1\n", "2\n", "999999999999999999\n", "1000000000000000000\n", "123456789012345678\n"])
    P("Climbing Stairs", "Dynamic Programming", "EASY",
      "You climb a staircase of `n` steps, taking 1 or 2 steps at a time. In how many different ways can you reach the top?\n\n**Input:** `n` (1 <= n <= 45).\n\n**Output:** the number of ways.",
      fn=stairs, samples=["3\n"], hidden=["1\n", "2\n", "10\n", "30\n", "45\n"])
    P("Minimum Coins", "Dynamic Programming", "MEDIUM",
      "You have unlimited coins of the given values. Find the fewest coins that make the amount exactly.\n\n**Input:** `n` (1 <= n <= 12), then `n` coin values, then the amount (0 <= amount <= 10000).\n\n**Output:** the fewest coins, or `-1` if the amount cannot be made.",
      fn=coins, samples=["3\n1 2 5\n11\n", "1\n2\n3\n"],
      hidden=["1\n7\n0\n", "3\n186 419 83\n6249\n", "4\n1 5 6 9\n11\n", "3\n2 5 10\n9999\n", "2\n5 7\n23\n"],
      check=(g_coins(), coins_brute))
    P("House Robber", "Dynamic Programming", "MEDIUM",
      "Houses in a row hold some money. You may not rob two neighbouring houses. Find the most you can take.\n\n**Input:** `n` (1 <= n <= 100000), then `n` amounts (0 to 1000).\n\n**Output:** the maximum total.",
      fn=robber, samples=["4\n1 2 3 1\n"], hidden=["1\n5\n", "2\n2 1\n", "5\n2 7 9 3 1\n", arr(rnd(12000, 0, 1000)), "3\n0 0 0\n"],
      check=(g_arr(10, 0, 20), robber_brute))
    P("Longest Increasing Subsequence", "Dynamic Programming", "MEDIUM",
      "A subsequence keeps the original order but may skip numbers. Find the length of the longest **strictly increasing** subsequence.\n\n**Input:** `n` (1 <= n <= 1000), then `n` integers.\n\n**Output:** the length.",
      fn=lis, samples=["8\n10 9 2 5 3 7 101 18\n"], hidden=["1\n5\n", "4\n7 7 7 7\n", "5\n5 4 3 2 1\n", arr(list(range(1000))), arr(rnd(1000, 0, 5000)), arr(rnd(1000, 0, 20))],
      check=(g_arr(10, 0, 9), lis_brute))
    P("0/1 Knapsack", "Dynamic Programming", "MEDIUM",
      "A bag holds at most `W` kg. Each item has a weight and a value and can be taken at most once. Maximise the total value.\n\n**Input:** first line `n W` (1 <= n <= 100, 1 <= W <= 1000); then `n` lines `weight value`.\n\n**Output:** the maximum total value.",
      fn=knap, samples=["3 50\n10 60\n20 100\n30 120\n"],
      hidden=["1 5\n10 100\n", "2 10\n5 10\n5 10\n", "4 7\n1 1\n3 4\n4 5\n5 7\n", "100 1000\n" + "\n".join(f"{R.randint(1, 200)} {R.randint(1, 500)}" for _ in range(100)) + "\n", "5 1\n1 1\n1 2\n1 3\n2 9\n3 9\n"],
      check=(g_knap(), knap_brute))
    P("Grid Paths with Blocks", "Dynamic Programming", "MEDIUM",
      "A robot starts at the top-left cell of a grid and must reach the bottom-right cell, moving only right or down. Cells marked `#` are blocked, `.` are free.\n\n**Input:** `r c` (1 <= r, c <= 18), then `r` lines of `c` characters.\n\n**Output:** the number of different paths (0 if none).",
      fn=paths, samples=["3 3\n...\n.#.\n...\n"],
      hidden=["1 1\n.\n", "2 2\n.#\n#.\n", "1 5\n.....\n", "18 18\n" + "\n".join("." * 18 for _ in range(18)) + "\n", "3 4\n....\n.##.\n....\n"],
      check=(g_paths(), paths_brute))
    P("Edit Distance", "Dynamic Programming", "HARD",
      "The minimum number of operations to turn word `a` into word `b`, where one operation inserts, deletes or replaces a single character.\n\n**Input:** two lines: word `a`, then word `b` (lowercase, length 1 to 100).\n\n**Output:** the minimum number of operations.",
      fn=edit, samples=["horse\nros\n"],
      hidden=["a\na\n", "abc\nxyz\n", "kitten\nsitting\n", "intention\nexecution\n", "".join(R.choice("abc") for _ in range(100)) + "\n" + "".join(R.choice("abc") for _ in range(100)) + "\n"],
      check=(g_words2(), edit_brute))
    P("Merge Overlapping Intervals", "Sorting", "MEDIUM",
      "Merge all intervals that overlap or touch (for example `1 3` and `3 5` become `1 5`).\n\n**Input:** `n` (1 <= n <= 10000), then `n` lines `l r` (l <= r), in any order.\n\n**Output:** the merged intervals in increasing order, one `l r` per line.",
      fn=merge, samples=["4\n1 3\n2 6\n8 10\n15 18\n"],
      hidden=["1\n5 5\n", "2\n1 4\n4 5\n", "3\n1 10\n2 3\n4 5\n", "3\n5 6\n1 2\n3 4\n", f"500\n" + "\n".join(f"{(l := R.randint(0, 10000))} {l + R.randint(0, 20)}" for _ in range(500)) + "\n"],
      check=(g_intervals(), merge_brute))
    P("Majority Element", "Arrays", "EASY",
      "**Input:** `n` (1 <= n <= 100000), then `n` integers.\n\n**Output:** the value that appears **more than n/2 times**, or `-1` if there is none.",
      fn=majority, samples=["5\n3 3 4 3 2\n"], hidden=["1\n8\n", "4\n1 1 2 2\n", "6\n2 2 2 1 1 1\n", arr([7] * 6000 + rnd(5000, 0, 6)), arr(rnd(1000, 0, 5))])
    P("Missing Number", "Math", "EASY",
      "`n` distinct numbers are taken from `0, 1, ..., n`, so exactly one number of that range is missing.\n\n**Input:** `n`, then the `n` numbers.\n\n**Output:** the missing number.",
      fn=missing, samples=["3\n3 0 1\n"], hidden=["1\n0\n", "1\n1\n", "2\n0 1\n", arr(R.sample([x for x in range(10001) if x != 4321], 10000)), arr(R.sample(range(1, 1001), 1000))])
    P("The Number That Appears Once", "Bit Manipulation", "EASY",
      "Every number appears **twice** except one, which appears once. Find it. A solution with XOR needs no extra memory.\n\n**Input:** `n` (odd, 1 <= n <= 100001), then `n` integers.\n\n**Output:** the single number.",
      fn=single, samples=["5\n4 1 2 1 2\n"], hidden=["1\n9\n", "3\n-5 7 7\n", "7\n5 5 9 2 2 7 7\n", arr([x for x in range(1, 3000) for _ in (0, 1)] + [12345])])
    P("Power of Two", "Bit Manipulation", "EASY",
      "**Input:** one integer `n` (1 <= n <= 10^18).\n\n**Output:** `Yes` if `n` is a power of two (1, 2, 4, 8, ...), otherwise `No`. Try it without a loop using `n & (n - 1)`.",
      fn=pow2, samples=["16\n", "18\n"], hidden=["1\n", "2\n", "3\n", "1024\n", "576460752303423488\n", "576460752303423487\n"])
    P("Spiral Order of a Matrix", "Matrix", "MEDIUM",
      "Print the elements of a matrix in spiral order: along the top row to the right, down the right column, back along the bottom row, up the left column, then inward.\n\n**Input:** `r c` (1 <= r, c <= 20), then the `r * c` numbers row by row.\n\n**Output:** all numbers in spiral order on one line.",
      fn=spiral, samples=["3 3\n1 2 3\n4 5 6\n7 8 9\n"],
      hidden=["1 1\n5\n", "1 4\n1 2 3 4\n", "4 1\n1\n2\n3\n4\n", "3 4\n1 2 3 4\n5 6 7 8\n9 10 11 12\n", "20 20\n" + " ".join(str(i) for i in range(400)) + "\n"],
      check=(g_matrix(), spiral_brute))
    P("Rotate a Matrix by 90 Degrees", "Matrix", "MEDIUM",
      "Rotate a square matrix **clockwise** by 90 degrees.\n\n**Input:** `n` (1 <= n <= 20), then `n * n` numbers row by row.\n\n**Output:** the rotated matrix, one row per line.",
      fn=rot90, samples=["3\n1 2 3\n4 5 6\n7 8 9\n"], hidden=["1\n7\n", "2\n1 2\n3 4\n", "4\n" + " ".join(str(i) for i in range(16)) + "\n", "20\n" + " ".join(str(i) for i in range(400)) + "\n"])
    P("Pascal's Triangle Row", "Math", "EASY",
      "Row `n` (starting from row 0) of Pascal's triangle has the values C(n,0), C(n,1), ..., C(n,n).\n\n**Input:** `n` (0 <= n <= 30).\n\n**Output:** the row, separated by spaces.",
      fn=pascal, samples=["4\n"], hidden=["0\n", "1\n", "2\n", "10\n", "30\n"])
    P("Count the Islands", "Graphs", "MEDIUM",
      "A grid of `1` (land) and `0` (water). An island is a group of land cells connected up, down, left or right. Count the islands.\n\n**Input:** `r c` (1 <= r, c <= 100), then `r` lines of `c` characters.\n\n**Output:** the number of islands.",
      fn=islands, samples=["4 5\n11000\n11000\n00100\n00011\n"],
      hidden=["1 1\n1\n", "1 1\n0\n", "3 3\n101\n010\n101\n", grid_text(30, 30, 0.45), grid_text(100, 100, 0.5), "2 2\n11\n11\n"],
      check=(lambda: grid_text(R.randint(1, 6), R.randint(1, 6), 0.5), islands_brute))
    P("Next Greater Element", "Stack", "MEDIUM",
      "For every number, find the first number to its **right** that is larger.\n\n**Input:** `n` (1 <= n <= 100000), then `n` integers.\n\n**Output:** `n` numbers: the next greater element of each, or `-1` if none.",
      fn=next_greater, samples=["5\n4 5 2 25 7\n"], hidden=["1\n3\n", "4\n5 4 3 2\n", "4\n1 2 3 4\n", arr(rnd(2000, -50, 50)), arr(sorted(rnd(1500, 0, 100000)))],
      check=(g_arr(10, -5, 9), next_greater_brute))
    P("Days Until a Warmer Day", "Stack", "MEDIUM",
      "Given daily temperatures, for each day print how many days you must wait for a warmer day. Print `0` if there is none.\n\n**Input:** `n` (1 <= n <= 100000), then `n` temperatures.\n\n**Output:** `n` numbers.",
      fn=warmer, samples=["8\n73 74 75 71 69 72 76 73\n"], hidden=["1\n50\n", "3\n30 40 50\n", "3\n50 40 30\n", arr(rnd(2000, 20, 45)), arr(rnd(1000, 30, 31))],
      check=(g_arr(10, 1, 9), warmer_brute))
    P("Subarrays with Sum K", "Hashing", "MEDIUM",
      "Count the blocks of consecutive numbers (subarrays) whose sum is exactly `k`. Numbers can be negative, so a sliding window will not work; think of prefix sums and a hash map.\n\n**Input:** `n` (1 <= n <= 2000), then `n` integers, then `k`.\n\n**Output:** the count.",
      fn=sub_k, samples=["3\n1 1 1\n2\n"], hidden=["1\n5\n5\n", "1\n5\n3\n", "5\n1 -1 1 -1 1\n0\n", arr(rnd(2000, -5, 5), 3), "4\n0 0 0 0\n0\n"],
      check=(g_arr_extra(lambda a: R.randint(-4, 6), 9, -4, 6), sub_k_brute))
    P("Kth Largest Element", "Sorting", "MEDIUM",
      "**Input:** `n` (1 <= n <= 100000), then `n` integers, then `k` (1 <= k <= n).\n\n**Output:** the k-th largest value when the numbers are sorted from largest to smallest (equal values count separately).",
      fn=kth, samples=["6\n3 2 1 5 6 4\n2\n"], hidden=["1\n9\n1\n", "5\n7 7 7 7 7\n3\n", "4\n-1 -2 -3 -4\n4\n", arr(rnd(5000, -10**6, 10**6), 2500), arr(rnd(2000, 0, 100), 1)])
    P("Maximum Product Subarray", "Dynamic Programming", "MEDIUM",
      "Find the largest product of a block of consecutive numbers (at least one number). Negative numbers and zeros make this tricky.\n\n**Input:** `n` (1 <= n <= 15), then `n` integers with absolute value at most 10.\n\n**Output:** the largest product.",
      fn=max_prod, samples=["4\n2 3 -2 4\n"], hidden=["1\n-3\n", "3\n-2 0 -1\n", "4\n-2 3 -4 -1\n", arr(rnd(15, -10, 10)), "5\n0 0 -5 0 0\n"],
      check=(g_arr(8, -4, 4), max_prod_brute))
    P("Trapping Rain Water", "Two Pointers", "HARD",
      "Bars of the given heights (each width 1) stand side by side. After rain, how many units of water are trapped between the bars?\n\n**Input:** `n` (1 <= n <= 100000), then `n` heights (0 to 10000).\n\n**Output:** the total units of trapped water.",
      fn=rain, samples=["12\n0 1 0 2 1 0 1 3 2 1 2 1\n"], hidden=["1\n5\n", "3\n3 0 3\n", "5\n1 2 3 4 5\n", arr(rnd(3000, 0, 100)), "6\n4 2 0 3 2 5\n"],
      check=(g_arr(10, 0, 6), rain_brute))
    P("Longest Palindromic Substring", "Strings", "MEDIUM",
      "**Input:** one line of lowercase letters (length 1 to 1000).\n\n**Output:** the length of the longest block of consecutive characters that reads the same forwards and backwards.",
      fn=pal_len, samples=["babad\n", "cbbd\n"], hidden=["a\n", "abcde\n", "aaaa\n", "forgeeksskeegfor\n", "".join(R.choice("ab") for _ in range(1000)) + "\n"],
      check=(g_str("ab", 12), pal_len_brute))
    P("Count the Primes", "Math", "MEDIUM",
      "**Input:** one integer `n` (0 <= n <= 5000000).\n\n**Output:** how many prime numbers are **less than** `n`. Use the Sieve of Eratosthenes; testing each number separately is too slow.",
      fn=primes, samples=["10\n"], hidden=["0\n", "2\n", "3\n", "100\n", "1000000\n", "5000000\n"],
      check=(lambda: f"{R.randint(0, 300)}\n", primes_brute))
    P("Jump Game", "Greedy", "MEDIUM",
      "You stand on the first position of a list. Each number tells the **farthest** you can jump forward from there. Can you reach the last position?\n\n**Input:** `n` (1 <= n <= 100000), then `n` non-negative integers.\n\n**Output:** `Yes` or `No`.",
      fn=jump, samples=["5\n2 3 1 1 4\n", "5\n3 2 1 0 4\n"], hidden=["1\n0\n", "2\n0 1\n", "2\n1 0\n", arr(rnd(5000, 1, 5)), arr(rnd(5000, 0, 2))],
      check=(g_arr(9, 0, 4), jump_brute))
    P("Reverse the Words", "Strings", "EASY",
      "**Input:** one line with words separated by one or more spaces.\n\n**Output:** the words in reverse order, separated by a single space.",
      fn=rev_words, samples=["the sky is blue\n"], hidden=["hello\n", "  a   good   example  \n", "one two\n", " ".join(words(200)) + "\n"])
    P("Roman Numeral to Integer", "Strings", "EASY",
      "Symbols: I=1, V=5, X=10, L=50, C=100, D=500, M=1000. A smaller symbol before a larger one is subtracted (IV = 4, IX = 9, XL = 40, and so on).\n\n**Input:** one valid Roman numeral (value 1 to 3999).\n\n**Output:** its value.",
      fn=roman, samples=["III\n", "MCMXCIV\n"], hidden=["IV\n", "IX\n", "LVIII\n", "MMMCMXCIX\n", "XLII\n"])
    P("Compress the String", "Strings", "EASY",
      "Replace each run of the same character by the character followed by the run length: `aaabcc` becomes `a3b1c2`.\n\n**Input:** one line of lowercase letters (length 1 to 100000).\n\n**Output:** the compressed string.",
      fn=rle, samples=["aaabcc\n"], hidden=["a\n", "abc\n", "zzzzzzzzzzzz\n", "a" * 5000 + "b" * 3000 + "\n", "aabbaabb\n"])
    P("Leap Year", "Basics", "EASY",
      "A year is a leap year if it is divisible by 4, except century years, which must be divisible by 400.\n\n**Input:** one year (1 to 9999).\n\n**Output:** `Yes` or `No`.",
      fn=leap, samples=["2024\n", "1900\n"], hidden=["2000\n", "2023\n", "2100\n", "4\n", "400\n"])
    P("Reverse a Number", "Basics", "EASY",
      "**Input:** one integer (up to 9 digits, may be negative).\n\n**Output:** its digits reversed, keeping the sign. Leading zeros vanish (`120` becomes `21`).",
      fn=rev_num, samples=["1234\n", "-120\n"], hidden=["0\n", "7\n", "1000\n", "123456789\n", "-905\n"])
    P("Count the Digits", "Basics", "EASY",
      "**Input:** one integer (up to 18 digits, may be negative).\n\n**Output:** how many digits it has (the sign does not count; `0` has one digit).",
      fn=count_digits, samples=["12345\n"], hidden=["0\n", "-9\n", "1000000\n", "999999999999999999\n", "-100\n"])
