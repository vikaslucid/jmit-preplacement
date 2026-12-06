# Load benchmark

Environment

- os: Windows 11 10.0 (amd64)
- cpuCores: 18
- cpuModel: unknown
- jvm: OpenJDK 64-Bit Server VM 17.0.19
- jvmMaxHeapMb: 3952
- database: MySQL 8.0.34 at jdbc:mysql://192.168.1.6:3306/preplacement_bench
- note: MySQL 8.0.34 on a second machine (desktop, wired); load generator on a laptop over Wi-Fi
- departmentViewCacheSeconds: 0
- transport: real HTTP over loopback, embedded Tomcat, JDK HttpClient
- students: 200
- attemptsPerStudent: 72
- runsPerLevel: 5
- requestsPerRun: 600
- date: 2026-12-06T14:05:39.912870900Z

| threads | throughput req/s (median, min-max) | p50 ms | p95 ms | p99 ms | error rate |
|---|---|---|---|---|---|
| 1 | 11 (10-12) | 88.3 | 138.0 | 184.1 | 0.00% |
| 10 | 45 (44-46) | 175.9 | 589.5 | 780.9 | 0.00% |
| 50 | 47 (42-49) | 801.2 | 2703.3 | 3522.6 | 0.00% |

Per-request-kind latency for every level is in benchmark-results.json (byRequestKind).
