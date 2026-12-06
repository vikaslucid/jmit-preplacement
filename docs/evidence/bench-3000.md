# Load benchmark

Environment

- os: Linux 6.18.44-fc-v1252 (amd64)
- cpuCores: 2
- cpuModel: Intel(R) Xeon(R) Processor @ 2.10GHz
- jvm: OpenJDK 64-Bit Server VM 21.0.13.1
- jvmMaxHeapMb: 1536
- database: H2 in-memory (embedded)
- transport: real HTTP over loopback, embedded Tomcat, JDK HttpClient
- students: 3000
- attemptsPerStudent: 72
- runsPerLevel: 5
- requestsPerRun: 300
- date: 2026-12-05T16:26:11.673320110Z

| threads | throughput req/s (median, min-max) | p50 ms | p95 ms | p99 ms | error rate |
|---|---|---|---|---|---|
| 1 | 22 (18-26) | 5.3 | 89.5 | 864.9 | 0.00% |
| 10 | 13 (10-20) | 26.6 | 5209.7 | 20385.8 | 0.00% |
| 50 | 25 (21-49) | 153.5 | 5370.4 | 13309.1 | 0.00% |

Per-request-kind latency for every level is in benchmark-results.json (byRequestKind).
