# The code runner: compilers for C, C++, Java and Python in one small image. It starts as root only to hand each run to an
# unprivileged user id; capabilities are cut down to that in docker-compose.yml.
FROM eclipse-temurin:17-jdk
RUN apt-get update && apt-get install -y --no-install-recommends python3 gcc g++ libc6-dev \
    && rm -rf /var/lib/apt/lists/*
COPY runner.py selftest.py /app/
WORKDIR /app
EXPOSE 9000
CMD ["python3", "/app/runner.py"]
