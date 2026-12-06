# Load benchmark

Environment

- os: Windows 11 10.0 (amd64)
- cpuCores: 18
- cpuModel: unknown
- jvm: OpenJDK 64-Bit Server VM 17.0.19
- jvmMaxHeapMb: 3952
- database: MySQL 8.0.34 at jdbc:mysql://192.168.1.6:3306/preplacement_bench
- note: MySQL 8.0.34 on a second machine (desktop, wired); load generator on a laptop over Wi-Fi
- departmentViewCacheSeconds: 10
- transport: real HTTP over loopback, embedded Tomcat, JDK HttpClient
- students: 200
- attemptsPerStudent: 72
- runsPerLevel: 5
- requestsPerRun: 600
- date: 2026-12-06T14:15:39.842190700Z

| threads | throughput req/s (median, min-max) | p50 ms | p95 ms | p99 ms | error rate |
|---|---|---|---|---|---|
| 1 | 12 (11-12) | 86.0 | 129.5 | 169.4 | 0.00% |
| 10 | 48 (33-49) | 174.9 | 584.7 | 754.4 | 0.00% |
| 50 | 48 (46-49) | 744.8 | 2682.6 | 3488.4 | 0.00% |

Per-request-kind latency for every level is in benchmark-results.json (byRequestKind).
