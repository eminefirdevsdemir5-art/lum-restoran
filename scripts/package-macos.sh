#!/usr/bin/env bash
# ============================================================================
# LUMÉ RESTAURANT – macOS TAŞINABİLİR MASAÜSTÜ PAKETİ (jpackage -> .app)
# Mac bilgisayarlarda (Apple Silicon veya Intel) yerel LumeRestaurant.app üretir.
# ============================================================================
set -euo pipefail

if [ "$(uname -s)" != "Darwin" ]; then
    echo "[HATA] Bu betik yalnizca macOS uzerinde calistirilabilir."
    exit 1
fi

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
PROJECT_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
cd "$PROJECT_ROOT"

if MAC_JAVA_HOME="$(/usr/libexec/java_home -v 21+ 2>/dev/null)"; then
    export JAVA_HOME="$MAC_JAVA_HOME"
    export PATH="${JAVA_HOME}/bin:${PATH}"
fi

echo "[1/3] Maven ile macOS icin tum moduller paketleniyor..."
bash "$PROJECT_ROOT/mvnw" clean package -DskipTests

STAGING="${PROJECT_ROOT}/build-package/input-macos"
DIST_DIR="${PROJECT_ROOT}/dist"
rm -rf "$STAGING" "${DIST_DIR}/LumeRestaurant.app"
mkdir -p "$STAGING" "$DIST_DIR"

cp "${PROJECT_ROOT}/lume-desktop/target/lume-desktop-1.0.0.jar" "$STAGING/"
cp "${PROJECT_ROOT}/lume-desktop/target/libs/"*.jar "$STAGING/"

ICON_ARGS=()
PNG_ICON="${PROJECT_ROOT}/lume-desktop/src/main/resources/icons/lume_icon.png"
if [ -f "$PNG_ICON" ] && command -v sips >/dev/null 2>&1 && command -v iconutil >/dev/null 2>&1; then
    ICONSET="${PROJECT_ROOT}/build-package/lume.iconset"
    rm -rf "$ICONSET"
    mkdir -p "$ICONSET"
    for sz in 16 32 128 256 512; do
        sips -z "$sz" "$sz" "$PNG_ICON" --out "${ICONSET}/icon_${sz}x${sz}.png" >/dev/null 2>&1 || true
        sz2=$((sz * 2))
        sips -z "$sz2" "$sz2" "$PNG_ICON" --out "${ICONSET}/icon_${sz}x${sz}@2x.png" >/dev/null 2>&1 || true
    done
    ICNS_OUT="${PROJECT_ROOT}/build-package/lume_icon.icns"
    if iconutil -c icns "$ICONSET" -o "$ICNS_OUT" 2>/dev/null; then
        ICON_ARGS=(--icon "$ICNS_OUT")
    fi
fi

echo "[2/3] jpackage ile LumeRestaurant.app olusturuluyor..."
jpackage \
    --type app-image \
    --name "LumeRestaurant" \
    --app-version "1.0.0" \
    --vendor "Lume Restaurant" \
    --description "Lume Restaurant - Profesyonel Masaustu Restoran Otomasyonu" \
    --input "$STAGING" \
    --main-jar "lume-desktop-1.0.0.jar" \
    --main-class "com.lume.desktop.DesktopLauncher" \
    "${ICON_ARGS[@]}" \
    --dest "$DIST_DIR" \
    --java-options "-Dfile.encoding=UTF-8"

echo "[3/3] TAMAMLANDI! macOS uygulamasi: ${DIST_DIR}/LumeRestaurant.app"
echo "Calistirmak icin LumeRestaurant.command dosyasina cift tiklayabilirsiniz."
