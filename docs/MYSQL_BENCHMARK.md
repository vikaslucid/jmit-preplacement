# Running the load benchmark against MySQL

The published numbers in `docs/evidence/` were measured with an in-memory H2 database. They say nothing about MySQL,
which is what the system uses in production. This guide repeats the same benchmark against MySQL on a separate machine.

## What you need

- Machine A: runs the application and the load generator (the test does both in one process). Java 17 and Maven.
- Machine B: runs MySQL. Docker.
- A and B on the same wired network if possible. Note it if you use Wi-Fi.

## Steps

1. **On machine B**, start a throw-away MySQL (same version and durability settings as production):

   ```
   set BENCH_DB_PASSWORD=choose-something
   set BENCH_DB_ROOT_PASSWORD=choose-something-else
   docker compose -f tools/benchmark/mysql-bench-compose.yml up -d
   ```

   Find B's address on the network (for example with `ipconfig`) and make sure A can reach port 3306.

2. **On machine A**, measure the network delay and write the average down: `ping -n 20 ADDRESS_OF_B`.

3. **On machine A**, from the `backend` folder, run the benchmark twice: cache off, then cache on (the production
   setting). In PowerShell keep every `-D` argument in quotes. Replace ADDRESS_OF_B and the password.

   ```
   mvn test "-Dtest=LoadBenchmarkTest" "-Dbenchmark=true" "-Dbenchmark.cache=0" "-Dbenchmark.students=200" "-Dbenchmark.db.url=jdbc:mysql://ADDRESS_OF_B:3306/preplacement_bench?rewriteBatchedStatements=true&useSSL=false&allowPublicKeyRetrieval=true" "-Dbenchmark.db.user=bench" "-Dbenchmark.db.password=YOUR_BENCH_DB_PASSWORD" "-Dbenchmark.note=MySQL 8.4 on a second machine, wired LAN"
   ```

   Copy `target/benchmark-results.json` and `target/benchmark-results.md` to `docs/evidence/` as
   `mysql-200-cache0.json` and `mysql-200-cache0.md`. Then repeat with `"-Dbenchmark.cache=10"` and save as
   `mysql-200-cache10.json` and `.md`.

4. Optional, for the 3,000-student case: repeat both with `"-Dbenchmark.students=3000"` and save as
   `mysql-3000-cache0` and `mysql-3000-cache10`.

5. **On machine B**, remove the test database: `docker compose -f tools/benchmark/mysql-bench-compose.yml down -v`.

## While it runs

Close other programs on both machines, keep both plugged in, and do not use them. If one run looks strange, repeat it
and keep both results.

## What to write down

Machine A and machine B: CPU model, number of cores, RAM. Wired or Wi-Fi. The average ping from step 2. The test
records the database product and version, the cache setting, the number of students and the JVM by itself.

## Safety

The test profile recreates the database schema every time (`ddl-auto=create-drop`). To protect real data the test
refuses to start unless the database URL contains the word `bench`. Never point it at the production database.

## What this benchmark still does not show

The load generator shares machine A with the application, the workload is a fixed synthetic mix, and one network and
one pair of machines were used. Report it as measured on those machines, not as a capacity promise.
