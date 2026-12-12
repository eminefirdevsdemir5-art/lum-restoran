#!/usr/bin/env bash
# Lumé Restaurant – macOS Çift Tıklama Başlatıcısı
DIR="$(cd "$(dirname "$0")" && pwd)"
exec bash "$DIR/scripts/start-lume.sh" "$@"
