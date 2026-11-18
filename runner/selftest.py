"""
Checks the runner end to end: all four languages work, and the safety limits really stop bad programs.
Run on the server with:   docker compose exec runner python3 /app/selftest.py
"""
import json
import sys
import urllib.request

URL = "http://localhost:9000/run"
ADD = {
    "python": "a,b=map(int,input().split())\nprint(a+b)",
    "c": '#include <stdio.h>\nint main(){int a,b;scanf("%d %d",&a,&b);printf("%d\\n",a+b);return 0;}',
    "cpp": "#include <iostream>\nint main(){int a,b;std::cin>>a>>b;std::cout<<a+b<<std::endl;}",
    "java": "import java.util.*;public class Main{public static void main(String[] x){Scanner s=new Scanner(System.in);System.out.println(s.nextInt()+s.nextInt());}}",
}
failures = 0


def call(language, code, tests, limit=1):
    req = urllib.request.Request(URL, json.dumps({"language": language, "code": code, "tests": tests, "timeLimitSeconds": limit}).encode())
    return json.loads(urllib.request.urlopen(req, timeout=60).read())


def check(name, ok):
    global failures
    print(("PASS  " if ok else "FAIL  ") + name)
    failures += 0 if ok else 1


for lang, src in ADD.items():
    r = call(lang, src, [{"input": "2 3", "expected": "5"}, {"input": "4 4", "expected": "9"}])
    check(f"{lang}: right answer passes, wrong answer is caught", [x["status"] for x in r["results"]] == ["OK", "WRONG_ANSWER"])
check("compile error is reported", "compileError" in call("c", "int main(){", [{"input": "", "expected": ""}]))
check("infinite loop is stopped (TIME_LIMIT)", call("python", "while True: pass", [{"input": "", "expected": ""}])["results"][0]["status"] == "TIME_LIMIT")
check("huge memory use is stopped (RUNTIME_ERROR)", call("python", "x=[0]*(10**9)", [{"input": "", "expected": ""}])["results"][0]["status"] == "RUNTIME_ERROR")
check("crash is reported (RUNTIME_ERROR)", call("python", "import sys\nsys.exit(3)", [{"input": "", "expected": ""}])["results"][0]["status"] == "RUNTIME_ERROR")
net = call("python", "import urllib.request\ntry:\n    urllib.request.urlopen('http://example.com',timeout=3)\n    print('online')\nexcept Exception:\n    print('offline')", [{"input": "", "expected": "offline"}], 5)
check("program cannot reach the internet", net["results"][0]["status"] == "OK")
sys.exit(1 if failures else 0)
