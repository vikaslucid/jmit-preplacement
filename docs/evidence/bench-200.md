# Load benchmark

Environment

- os: Linux 6.18.44-fc-v1252 (amd64)
- cpuCores: 2
- cpuModel: Intel(R) Xeon(R) Processor @ 2.10GHz
- jvm: OpenJDK 64-Bit Server VM 21.0.13.1
- jvmMaxHeapMb: 1536
- database: H2 in-memory (embedded)
- transport: real HTTP over loopback, embedded Tomcat, JDK HttpClient
- students: 200
- attemptsPerStudent: 72
- runsPerLevel: 5
- requestsPerRun: 600
- date: 2026-12-05T16:22:53.980618301Z

| threads | throughput req/s (median, min-max) | p50 ms | p95 ms | p99 ms | error rate |
|---|---|---|---|---|---|
| 1 | 73 (57-77) | 4.1 | 87.9 | 129.6 | 0.00% |
| 10 | 54 (46-62) | 17.3 | 784.5 | 4236.1 | 0.00% |
| 50 | 55 (49-76) | 142.0 | 5201.7 | 10615.8 | 0.00% |

Per-request-kind latency for every level is in benchmark-results.json (byRequestKind).
