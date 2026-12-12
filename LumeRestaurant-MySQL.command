#!/usr/bin/env bash
# Lumé Restaurant – macOS Yerel MySQL Başlatıcısı
DIR="$(cd "$(dirname "$0")" && pwd)"
LUME_DB_MODE=mysql exec bash "$DIR/scripts/start-lume.sh" "$@"
