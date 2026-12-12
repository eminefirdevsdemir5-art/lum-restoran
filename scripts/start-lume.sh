#!/usr/bin/env bash
# ============================================================================
# LUMÉ RESTAURANT – GÜVENLİ TEK TIKLA macOS & LINUX BAŞLATICI
# - Java 21+ ortamını otomatik bulur (Apple Silicon & Intel Mac + Linux).
# - Yerel MySQL varsa kullanır; yoksa gömülü kalıcı veritabanıyla (portable)
#   sıfır kurulumla çalışır.
# - Backend zaten çalışmıyorsa arka planda başlatır, uygulama kapanınca kapatır.
# ============================================================================
set -euo pipefail

PROFILE="${1:-demo}"
PORT="${2:-8085}"
DB_MODE="${LUME_DB_MODE:-portable}"

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
PROJECT_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
cd "$PROJECT_ROOT"

echo "==============================================="
echo "  LUMÉ RESTAURANT - A Taste of Elegance"
echo "  macOS / Linux Baslatici"
echo "==============================================="

# 1. Java 21+ otomatik tespiti
check_java_21() {
    local jbin="$1"
    if [ -x "$jbin" ]; then
        local ver
        ver="$("$jbin" -version 2>&1 | awk -F '"' '/version/ {print $2}' | awk -F '.' '{print ($1 == "1" ? $2 : $1)}')"
        if [ -n "$ver" ] && [ "$ver" -ge 21 ] 2>/dev/null; then
            return 0
        fi
    fi
    return 1
}

JAVA_BIN=""
if [ -n "${JAVA_HOME:-}" ] && check_java_21 "${JAVA_HOME}/bin/java"; then
    JAVA_BIN="${JAVA_HOME}/bin/java"
elif [ "$(uname -s)" = "Darwin" ]; then
    if MAC_JAVA_HOME="$(/usr/libexec/java_home -v 21+ 2>/dev/null)" && check_java_21 "${MAC_JAVA_HOME}/bin/java"; then
        export JAVA_HOME="$MAC_JAVA_HOME"
        JAVA_BIN="${JAVA_HOME}/bin/java"
    else
        for candidate in \
            "/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home" \
            "/usr/local/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home" \
            /Library/Java/JavaVirtualMachines/*21*.jdk/Contents/Home \
            /Library/Java/JavaVirtualMachines/temurin-*.jdk/Contents/Home; do
            if check_java_21 "${candidate}/bin/java"; then
                export JAVA_HOME="$candidate"
                JAVA_BIN="${JAVA_HOME}/bin/java"
                break
            fi
        done
    fi
fi

if [ -z "$JAVA_BIN" ] && command -v java >/dev/null 2>&1 && check_java_21 "$(command -v java)"; then
    JAVA_BIN="$(command -v java)"
fi

if [ -z "$JAVA_BIN" ]; then
    echo ""
    echo "[HATA] Java 21 (JDK 21) bulunamadi!"
    if [ "$(uname -s)" = "Darwin" ]; then
        echo "Mac'e kurmak icin su komutlardan birini kullanin:"
        echo "  1) Homebrew ile:  brew install --cask temurin@21"
        echo "  2) Tarayicidan:   https://adoptium.net/temurin/releases/?version=21"
    else
        echo "Linux'a kurmak icin: sudo apt install openjdk-21-jdk  (veya Adoptium JDK 21)"
    fi
    echo ""
    exit 1
fi

if [ -n "${JAVA_HOME:-}" ]; then
    export PATH="${JAVA_HOME}/bin:${PATH}"
fi
echo "[JAVA] Kullanilan Java: $("$JAVA_BIN" -version 2>&1 | head -n 1)"

# 2. Veritabanı modu tespiti (MySQL varsa isteğe bağlı MySQL, yoksa gömülü portable)
mysql_reachable() {
    if command -v nc >/dev/null 2>&1; then
        nc -z -w 1 127.0.0.1 3306 >/dev/null 2>&1 && return 0
    fi
    (exec 3<>/dev/tcp/127.0.0.1/3306) >/dev/null 2>&1 && return 0
    return 1
}

USE_PORTABLE=1
if [ "$DB_MODE" = "portable" ]; then
    USE_PORTABLE=1
elif [ "$DB_MODE" = "mysql" ]; then
    USE_PORTABLE=0
    if [ -z "${LUME_DB_PASSWORD:-}" ] && [ -t 0 ]; then
        echo "[BILGI] MySQL modu secildi."
        printf "MySQL 'root' sifresi (bos ise Enter): "
        stty -echo 2>/dev/null || true
        read -r INPUT_PW || INPUT_PW=""
        stty echo 2>/dev/null || true
        echo ""
        export LUME_DB_PASSWORD="$INPUT_PW"
    fi
else
    if [ -n "${LUME_DB_PASSWORD:-}" ] && mysql_reachable; then
        USE_PORTABLE=0
    else
        USE_PORTABLE=1
    fi
fi

if [ "$USE_PORTABLE" -eq 1 ]; then
    ACTIVE_PROFILES="${PROFILE},portable"
    echo "[VERITABANI] Tasinabilir gomulu veritabani aktif (./data/lume_restaurant.mv.db) - MySQL gerekmez."
else
    ACTIVE_PROFILES="${PROFILE}"
    echo "[VERITABANI] Yerel MySQL sunucusu kullanilacak (localhost:3306)."
fi

export LUME_BACKEND_PORT="$PORT"
export LUME_API_BASE_URL="http://localhost:${PORT}"
export SPRING_PROFILES_ACTIVE="$ACTIVE_PROFILES"

# 3. Backend JAR kontrolü
BACKEND_JAR="${PROJECT_ROOT}/lume-backend/target/lume-backend-1.0.0.jar"
if [ ! -f "$BACKEND_JAR" ]; then
    echo "[DERLEME] Proje ilk kez derleniyor..."
    bash "$PROJECT_ROOT/mvnw" clean install -DskipTests
fi

# 4. Backend başlatma ve temiz kapanış
STARTED_BY_ME=0
BACKEND_PID=""
HEALTH_URL="http://localhost:${PORT}/api/v1/system/health"

cleanup() {
    if [ "$STARTED_BY_ME" -eq 1 ] && [ -n "$BACKEND_PID" ] && kill -0 "$BACKEND_PID" 2>/dev/null; then
        echo "[KAPATMA] Yalnizca bu oturumun baslattigi Lume Backend kapatiliyor (PID ${BACKEND_PID})..."
        kill "$BACKEND_PID" 2>/dev/null || true
    fi
}
trap cleanup EXIT INT TERM

if curl -fsS --max-time 2 "$HEALTH_URL" >/dev/null 2>&1; then
    echo "[BACKEND] Mevcut Lume Backend (port ${PORT}) tespit edildi."
else
    echo "[BACKEND] Lume Backend baslatiliyor (port ${PORT}, profil: ${ACTIVE_PROFILES})..."
    mkdir -p "${PROJECT_ROOT}/logs" "${PROJECT_ROOT}/data"
    LOG_OUT="${PROJECT_ROOT}/logs/backend-out.log"
    LOG_ERR="${PROJECT_ROOT}/logs/backend-err.log"

    "$JAVA_BIN" -Dfile.encoding=UTF-8 -jar "$BACKEND_JAR" \
        "--spring.profiles.active=${ACTIVE_PROFILES}" \
        "--server.port=${PORT}" \
        >"$LOG_OUT" 2>"$LOG_ERR" &
    BACKEND_PID=$!
    STARTED_BY_ME=1

    READY=0
    for _ in $(seq 1 45); do
        sleep 1
        if ! kill -0 "$BACKEND_PID" 2>/dev/null; then
            echo "[HATA] Backend beklenmedik sekilde sonlandi. Son loglar:"
            tail -n 25 "$LOG_ERR" 2>/dev/null || true
            tail -n 25 "$LOG_OUT" 2>/dev/null || true
            exit 1
        fi
        if curl -fsS --max-time 2 "$HEALTH_URL" >/dev/null 2>&1; then
            READY=1
            break
        fi
    done
    if [ "$READY" -eq 1 ]; then
        echo "[BACKEND] Hazir!"
    else
        echo "[UYARI] Backend hazir olma suresi uzadi, Splash Screen baglantiyi bekleyecek..."
    fi
fi

# 5. JavaFX Masaüstü Uygulamasını Başlat
MAC_APP_BIN="${PROJECT_ROOT}/dist/LumeRestaurant.app/Contents/MacOS/LumeRestaurant"
if [ "$(uname -s)" = "Darwin" ] && [ -x "$MAC_APP_BIN" ]; then
    echo "[DESKTOP] Paketlenmis macOS uygulamasi aciliyor..."
    "$MAC_APP_BIN"
else
    COMMON_JAR="${HOME}/.m2/repository/com/lume/lume-common/1.0.0/lume-common-1.0.0.jar"
    if [ ! -f "$COMMON_JAR" ]; then
        echo "[HAZIRLIK] Ortak modul yerel Maven deposuna kuruluyor (ilk calistirmaya ozel)..."
        bash "$PROJECT_ROOT/mvnw" -N install -DskipTests
        bash "$PROJECT_ROOT/mvnw" -pl lume-common install -DskipTests
    fi
    echo "[DESKTOP] JavaFX masaustu uygulamasi aciliyor..."
    bash "$PROJECT_ROOT/mvnw" -pl lume-desktop javafx:run
fi
