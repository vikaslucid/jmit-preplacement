import json, random, subprocess, tempfile, os, sys, sqlite3, importlib
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, HERE)
HDR = "#include <stdio.h>\n#include <string.h>\n#include <stdlib.h>\n"
BANKS = [("c","bank_c"),("py","bank_py"),("java","bank_java"),("sql","bank_sql"),("web","bank_web"),
         ("back","bank_back"),("comm","bank_comm"),("inter","bank_inter"),("soft","bank_soft"),("intv","bank_intv"),("ds","bank_ds"),("apt","bank_apt"),("ai","bank_ai"),("gate","bank_gate"),("quant","bank_quant"),("eng","bank_eng"),("gk","bank_gk"),("bankaw","bank_bankaw")]

def run_code(lang, code, d):
    if lang == "c":
        src = os.path.join(d, "t.c"); open(src, "w").write(HDR + code + "\n")
        r = subprocess.run(["gcc","-w","-std=gnu11",src,"-o",os.path.join(d,"t")],capture_output=True,text=True)
        if r.returncode: return "COMPILE: "+r.stderr[:200]
        return subprocess.run([os.path.join(d,"t")],capture_output=True,text=True,timeout=5,cwd=d).stdout.strip()
    if lang == "python":
        r = subprocess.run([sys.executable,"-I","-c",code],capture_output=True,text=True,timeout=5,cwd=d)
        return (r.stdout if r.returncode==0 else "PYERR: "+r.stderr[-200:]).strip()
    if lang == "java":
        src = os.path.join(d,"Main.java")
        body = code if "class Main" in code else "public class Main {\n    public static void main(String[] args) {\n" + code + "\n    }\n}"
        open(src,"w").write("import java.util.*;\n"+body+"\n")
        r = subprocess.run(["javac","-nowarn","Main.java"],capture_output=True,text=True,cwd=d)
        if r.returncode: return "COMPILE: "+r.stderr[:300]
        r = subprocess.run(["java","-cp",d,"Main"],capture_output=True,text=True,timeout=10,cwd=d)
        return (r.stdout if r.returncode==0 else "JAVAERR: "+r.stderr[-200:]).strip()
    if lang == "js":
        open(os.path.join(d,"t.js"),"w").write(code)
        r = subprocess.run(["node","t.js"],capture_output=True,text=True,timeout=10,cwd=d)
        return (r.stdout if r.returncode==0 else "JSERR: "+r.stderr[-200:]).strip()
    if lang == "sql":
        con = sqlite3.connect(":memory:"); stmts = [s.strip() for s in code.split(";") if s.strip()]
        last = None
        for s in stmts:
            cur = con.execute(s); last = cur.fetchall() if s.upper().startswith("SELECT") else last
        return "; ".join(",".join("NULL" if v is None else str(v) for v in row) for row in last)
    raise ValueError(lang)

out, bad = {}, 0
for code_id, modname in BANKS:
    if not os.path.exists(os.path.join(HERE, modname + ".py")): continue
    mod = importlib.import_module(modname); lang = getattr(mod, "LANG", "c"); lst = []
    for sid, sname, qs in mod.SECTIONS:
        counts = {}
        for item in qs:
            lv = item["level"]; counts[lv] = counts.get(lv, 0) + 1
            key = f"{code_id}-{sid}-{lv[0].lower()}{counts[lv]}"
            opts = [item["correct"]] + item["wrong"]
            assert len(opts) == 4 and len(set(opts)) == 4, key
            random.Random(key).shuffle(opts)
            if item.get("verify") is not None:
                real = str(eval(item["verify"], {"F": __import__("fractions").Fraction}))
                if real != item["correct"]:
                    print("MISMATCH", key, "real=", repr(real), "claimed=", repr(item["correct"])); bad += 1
            if item["run"]:
                with tempfile.TemporaryDirectory() as d:
                    real = run_code(lang, item["code"], d)
                if real != item["correct"]:
                    print("MISMATCH", key, "real=", repr(real), "claimed=", repr(item["correct"])); bad += 1
            lst.append(dict(key=key, difficulty=lv, section=sname, text=item["text"], code=item["code"],
                            options=opts, correctIndex=opts.index(item["correct"]), explanation=item["why"]))
    out[code_id] = lst
    from collections import Counter
    print(code_id, len(lst), dict(Counter(x["difficulty"] for x in lst)))
print("problems:", bad)
if bad: sys.exit(1)
json.dump(out, open(os.path.join(HERE, "all_questions.json"), "w"), indent=1)
