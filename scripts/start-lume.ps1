# ============================================================================
# LUMÉ RESTAURANT – GÜVENLİ TEK TIKLA WINDOWS BAŞLATICI
# - Sistemde Java yoksa gömülü Java 21 runtime'ı otomatik kullanır.
# - Yerel MySQL varsa kullanır; yoksa gömülü kalıcı veritabanıyla (portable)
#   sıfır kurulumla çalışır.
# - Backend zaten çalışmıyorsa kendi arka plan sürecini başlatır.
# - JavaFX masaüstü uygulamasını açar.
# - Uygulama kapandığında YALNIZCA kendi başlattığı backend sürecini kapatır.
# ============================================================================
param(
    [string]$Profile = "demo",
    [int]$Port = 8085,
    [ValidateSet("portable", "mysql", "auto")]
    [string]$DbMode = "portable"
)

$ErrorActionPreference = "Stop"
$ProjectRoot = Split-Path -Parent $PSScriptRoot
Set-Location $ProjectRoot

Write-Host "===============================================" -ForegroundColor Yellow
Write-Host "  LUMÉ RESTAURANT - A Taste of Elegance" -ForegroundColor Yellow
Write-Host "===============================================" -ForegroundColor Yellow

# 0. Java 21 tespiti (sistemde yoksa gömülü runtime/bin/java.exe kullanılır)
$bundledJava = Join-Path $ProjectRoot "dist\LumeRestaurant\runtime\bin\java.exe"
$javaExe = $null
if (Get-Command "java" -ErrorAction SilentlyContinue) {
    $javaExe = "java"
} elseif (Test-Path $bundledJava) {
    $javaExe = $bundledJava
    Write-Host "[JAVA] Sistemde Java bulunamadi, gomulu Java 21 runtime kullaniliyor." -ForegroundColor Cyan
} else {
    throw "Java 21 bulunamadi. Lutfen Java 21 (Temurin JDK 21) kurun veya dist\LumeRestaurant\runtime klasorunu koruyun."
}

# 1. Veritabanı modu tespiti (auto: MySQL varsa MySQL/seçenek, yoksa gömülü portable)
if ($env:LUME_DB_MODE -in @("mysql", "portable", "auto")) {
    $DbMode = $env:LUME_DB_MODE
}

function Test-MysqlPort {
    try {
        $tcp = New-Object System.Net.Sockets.TcpClient
        $iar = $tcp.BeginConnect("127.0.0.1", 3306, $null, $null)
        $connected = $iar.AsyncWaitHandle.WaitOne(600, $false)
        if ($connected -and $tcp.Connected) {
            $tcp.EndConnect($iar)
            $tcp.Close()
            return $true
        }
        $tcp.Close()
    } catch {}
    return $false
}

$usePortable = $false
if ($DbMode -eq "portable") {
    $usePortable = $true
} elseif ($DbMode -eq "mysql") {
    $usePortable = $false
    if (-not $env:LUME_DB_PASSWORD) {
        Write-Host "[BILGI] MySQL modu secildi." -ForegroundColor Cyan
        $secPw = Read-Host "MySQL 'root' sifrenizi giriniz (bos ise Enter)" -AsSecureString
        $bstr = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($secPw)
        try { $env:LUME_DB_PASSWORD = [System.Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr) }
        finally { [System.Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr) }
    }
} else {
    if ($env:LUME_DB_PASSWORD -and (Test-MysqlPort)) {
        $usePortable = $false
    } else {
        $usePortable = $true
    }
}

$activeProfiles = if ($usePortable) { "$Profile,portable" } else { $Profile }
if ($usePortable) {
    Write-Host "[VERITABANI] Tasinabilir gomulu veritabani aktif (data\lume_restaurant.mv.db) - MySQL gerekmez." -ForegroundColor Green
} else {
    Write-Host "[VERITABANI] Yerel MySQL sunucusu kullanilacak (localhost:3306)." -ForegroundColor Cyan
}

$env:LUME_BACKEND_PORT = "$Port"
$env:LUME_API_BASE_URL = "http://localhost:$Port"
$env:SPRING_PROFILES_ACTIVE = $activeProfiles

# 2. Derlenmiş JAR kontrolü
$backendJar = Join-Path $ProjectRoot "lume-backend\target\lume-backend-1.0.0.jar"
$desktopJar = Join-Path $ProjectRoot "lume-desktop\target\lume-desktop-1.0.0.jar"
if (-not (Test-Path $backendJar) -or -not (Test-Path $desktopJar)) {
    Write-Host "[DERLEME] Proje ilk kez derleniyor..." -ForegroundColor Cyan
    & "$ProjectRoot\mvnw.cmd" clean install -DskipTests
    if ($LASTEXITCODE -ne 0) { throw "Maven derlemesi basarisiz oldu." }
}

# 3. Port kontrolü (doluysa başka uygulamayı kapatma, sağlık kontrolü yap)
$startedByMe = $false
$backendProc = $null
$healthUrl = "http://localhost:$Port/api/v1/system/health"

try {
    $null = Invoke-RestMethod -Uri $healthUrl -TimeoutSec 2
    Write-Host "[BACKEND] Mevcut Lumé Backend (port $Port) tespit edildi." -ForegroundColor Green
} catch {
    Write-Host "[BACKEND] Lumé Backend baslatiliyor (port $Port, profil: $activeProfiles)..." -ForegroundColor Cyan
    $logOut = Join-Path $ProjectRoot "logs\backend-out.log"
    $logErr = Join-Path $ProjectRoot "logs\backend-err.log"
    New-Item -ItemType Directory -Force -Path (Join-Path $ProjectRoot "logs"), (Join-Path $ProjectRoot "data") | Out-Null

    $backendProc = Start-Process -FilePath $javaExe `
        -ArgumentList "-Dfile.encoding=UTF-8", "-jar", "`"$backendJar`"", "--spring.profiles.active=$activeProfiles", "--server.port=$Port" `
        -WorkingDirectory $ProjectRoot `
        -RedirectStandardOutput $logOut `
        -RedirectStandardError $logErr `
        -WindowStyle Hidden -PassThru
    $startedByMe = $true

    $ready = $false
    for ($i = 0; $i -lt 45; $i++) {
        Start-Sleep -Seconds 1
        if ($backendProc.HasExited) {
            Write-Host "[HATA] Backend beklenmedik sekilde sonlandi. Log: $logErr" -ForegroundColor Red
            Get-Content $logErr -Tail 25 -ErrorAction SilentlyContinue
            Get-Content $logOut -Tail 25 -ErrorAction SilentlyContinue
            exit 1
        }
        try {
            $null = Invoke-RestMethod -Uri $healthUrl -TimeoutSec 2
            $ready = $true
            break
        } catch {}
    }
    if (-not $ready) {
        Write-Host "[UYARI] Backend hazir olma suresi uzadi, Splash Screen baglantiyi bekleyecek..." -ForegroundColor Yellow
    } else {
        Write-Host "[BACKEND] Hazir!" -ForegroundColor Green
    }
}

# 4. JavaFX Masaüstü Uygulamasını Başlat
try {
    $portableExe = Join-Path $ProjectRoot "dist\LumeRestaurant\LumeRestaurant.exe"
    if (Test-Path $portableExe) {
        Write-Host "[DESKTOP] Paketlenmis Windows uygulamasi aciliyor..." -ForegroundColor Green
        $deskProc = Start-Process -FilePath $portableExe -WorkingDirectory $ProjectRoot -PassThru
        $deskProc.WaitForExit()
    } else {
        Write-Host "[DESKTOP] JavaFX masaustu uygulamasi aciliyor..." -ForegroundColor Green
        & "$ProjectRoot\mvnw.cmd" -pl lume-desktop javafx:run
    }
} finally {
    if ($startedByMe -and $backendProc -and -not $backendProc.HasExited) {
        Write-Host "[KAPATMA] Yalnizca bu oturumun baslattigi Lumé Backend kapatiliyor (PID $($backendProc.Id))..." -ForegroundColor Cyan
        Stop-Process -Id $backendProc.Id -ErrorAction SilentlyContinue
    }
}
