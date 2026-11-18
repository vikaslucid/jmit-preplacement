#!/usr/bin/env bash
# Builds the React app, copies it into the Spring Boot project, and produces one runnable jar.
set -euo pipefail
cd "$(dirname "$0")"
(cd frontend && npm ci && npm run build)
rm -rf backend/src/main/resources/static
cp -r frontend/dist backend/src/main/resources/static
(cd backend && mvn -q package)
echo "Done. Run:  java -jar backend/target/preplacement-api-0.1.0.jar   then open http://localhost:8080"
