#!/usr/bin/env bash
# One-time setup: runs backup.sh every night at 02:30 server time. Safe to run again (it never adds a second entry).
set -euo pipefail
APP_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
chmod +x "$APP_DIR"/tools/backup.sh "$APP_DIR"/tools/restore.sh
LINE="30 2 * * * $APP_DIR/tools/backup.sh >> $HOME/backups/backup.log 2>&1"
mkdir -p "$HOME/backups"
( crontab -l 2>/dev/null | grep -v 'tools/backup.sh' || true; echo "$LINE" ) | crontab -
echo "Nightly backup is on (02:30). Running one now to prove it works..."
"$APP_DIR/tools/backup.sh"
