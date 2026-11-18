#!/usr/bin/env bash
# Makes one compressed copy of the whole database and keeps the newest 14.
# Run by cron every night (see install-backup.sh). Safe to run by hand too:   ./tools/backup.sh
# The MySQL root password is read from inside the database container, so no secret is written in this file.
set -euo pipefail

APP_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
BACKUP_DIR="${BACKUP_DIR:-$HOME/backups}"
KEEP="${KEEP:-14}"
STAMP="$(date +%Y%m%d-%H%M%S)"
OUT="$BACKUP_DIR/preplacement-$STAMP.sql.gz"
TMP="$OUT.partial"

mkdir -p "$BACKUP_DIR"
cd "$APP_DIR"

# --single-transaction gives a consistent snapshot without locking the app while the copy runs.
docker compose exec -T db sh -c 'mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" --single-transaction --routines --triggers --no-tablespaces preplacement' \
  | gzip -9 > "$TMP"

# A broken or empty file is worse than none: check it, then give it its real name.
gzip -t "$TMP"
if [ "$(gzip -dc "$TMP" | grep -c 'CREATE TABLE')" -lt 5 ]; then
  rm -f "$TMP"
  echo "Backup looks empty or incomplete; nothing was kept." >&2
  exit 1
fi
mv "$TMP" "$OUT"
chmod 600 "$OUT"

# Keep only the newest $KEEP copies.
ls -1t "$BACKUP_DIR"/preplacement-*.sql.gz 2>/dev/null | tail -n +"$((KEEP + 1))" | xargs -r rm -f --

echo "Backup saved: $OUT ($(du -h "$OUT" | cut -f1))"
