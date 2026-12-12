# ============================================================================
# LUMÉ RESTAURANT – WINDOWS TAŞINABİLİR MASAÜSTÜ PAKETİ (jpackage + jlink)
# VE MASAÜSTÜ / BAŞLAT MENÜSÜ KISAYOLU OLUŞTURUCU
# ============================================================================
$ErrorActionPreference = "Stop"
$ProjectRoot = Split-Path -Parent $PSScriptRoot
Set-Location $ProjectRoot

Write-Host "[1/4] Maven ile tum moduller paketleniyor..." -ForegroundColor Cyan
& "$ProjectRoot\mvnw.cmd" clean package -DskipTests
if ($LASTEXITCODE -ne 0) { throw "Maven package basarisiz." }

$staging = Join-Path $ProjectRoot "build-package\input"
$distDir = Join-Path $ProjectRoot "dist"
if (Test-Path $staging) { Remove-Item -Recurse -Force $staging }
if (Test-Path (Join-Path $distDir "LumeRestaurant")) { Remove-Item -Recurse -Force (Join-Path $distDir "LumeRestaurant") }
New-Item -ItemType Directory -Force -Path $staging, $distDir | Out-Null

Copy-Item "$ProjectRoot\lume-desktop\target\lume-desktop-1.0.0.jar" $staging
Copy-Item "$ProjectRoot\lume-desktop\target\libs\*.jar" $staging

$iconPath = Join-Path $ProjectRoot "lume-desktop\src\main\resources\icons\lume_icon.ico"

Write-Host "[2/4] jpackage ile gomulu Java 21 calisma ortamli Windows uygulamasi uretiliyor..." -ForegroundColor Cyan
jpackage `
    --type app-image `
    --name "LumeRestaurant" `
    --app-version "1.0.0" `
    --vendor "Lume Restaurant" `
    --description "Lume Restaurant - Profesyonel Masaustu Restoran Otomasyonu" `
    --input $staging `
    --main-jar "lume-desktop-1.0.0.jar" `
    --main-class "com.lume.desktop.DesktopLauncher" `
    --icon $iconPath `
    --dest $distDir `
    --java-options "-Dfile.encoding=UTF-8"

if ($LASTEXITCODE -ne 0) { throw "jpackage basarisiz oldu." }

# jpackage runtime/bin altindan java.exe'yi kaldirdigi icin, backend'in de
# sistemde Java kurulu olmayan Windows PC'lerde calismasi adina java.exe eklenir.
$jdkJavaExe = Join-Path (Split-Path -Parent (Get-Command jpackage).Source) "java.exe"
$runtimeBinDir = Join-Path $distDir "LumeRestaurant\runtime\bin"
if ((Test-Path $jdkJavaExe) -and (Test-Path $runtimeBinDir)) {
    Copy-Item $jdkJavaExe (Join-Path $runtimeBinDir "java.exe") -Force
}

Write-Host "[3/4] Masaustu ve Baslat Menusu kisayollari olusturuluyor..." -ForegroundColor Cyan
$wsh = New-Object -ComObject WScript.Shell
$targetBat = Join-Path $ProjectRoot "LumeRestaurant.bat"

$desktopDir = [Environment]::GetFolderPath("Desktop")
if (Test-Path $desktopDir) {
    $lnk = $wsh.CreateShortcut((Join-Path $desktopDir "Lumé Restaurant.lnk"))
    $lnk.TargetPath = $targetBat
    $lnk.WorkingDirectory = $ProjectRoot
    $lnk.IconLocation = $iconPath
    $lnk.Description = "Lumé Restaurant – A Taste of Elegance"
    $lnk.Save()
}

$startMenuDir = Join-Path ([Environment]::GetFolderPath("Programs")) "Lumé Restaurant"
New-Item -ItemType Directory -Force -Path $startMenuDir | Out-Null
$smLnk = $wsh.CreateShortcut((Join-Path $startMenuDir "Lumé Restaurant.lnk"))
$smLnk.TargetPath = $targetBat
$smLnk.WorkingDirectory = $ProjectRoot
$smLnk.IconLocation = $iconPath
$smLnk.Description = "Lumé Restaurant – Profesyonel Masaüstü Restoran Otomasyonu"
$smLnk.Save()

Write-Host "[4/4] TAMAMLANDI! Taşınabilir uygulama: $distDir\LumeRestaurant\LumeRestaurant.exe" -ForegroundColor Green
