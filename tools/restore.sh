#!/usr/bin/env bash
# Puts a backup back into the database. This REPLACES everything now in the database.
#   ./tools/restore.sh ~/backups/preplacement-20261117-023000.sql.gz
# It first saves a safety copy of the current data, so a wrong restore can itself be undone.
set -euo pipefail

FILE="${1:-}"
if [ -z "$FILE" ] || [ ! -f "$FILE" ]; then
  echo "Usage: ./tools/restore.sh <backup file>   (see: ls -1t ~/backups)" >&2
  exit 1
fi
gzip -t "$FILE"

APP_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$APP_DIR"

echo "This will REPLACE all students, scores, notices and accounts with the contents of:"
echo "  $FILE"
read -rp "Type RESTORE to continue: " ANSWER
[ "$ANSWER" = "RESTORE" ] || { echo "Cancelled. Nothing changed."; exit 1; }

echo "Saving a safety copy of the current data first..."
"$APP_DIR/tools/backup.sh"

echo "Stopping the app..."
docker compose stop app

echo "Restoring..."
docker compose exec -T db sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" -e "DROP DATABASE IF EXISTS preplacement; CREATE DATABASE preplacement CHARACTER SET utf8mb4;"'
gzip -dc "$FILE" | docker compose exec -T db sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" preplacement'

echo "Starting the app..."
docker compose start app
echo "Done. Wait about a minute, then open the site."
