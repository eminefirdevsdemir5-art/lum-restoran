@REM Lumé Restaurant Windows Maven Wrapper (Maven 3.9.9)
@echo off
setlocal enabledelayedexpansion

set "MAVEN_VERSION=3.9.9"
set "MAVEN_ZIP_URL=https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.9/apache-maven-3.9.9-bin.zip"
set "WRAPPER_HOME=%USERPROFILE%\.m2\wrapper\dists\apache-maven-3.9.9"
set "MVN_CMD=%WRAPPER_HOME%\apache-maven-3.9.9\bin\mvn.cmd"

if not exist "%MVN_CMD%" (
    echo [Lume Wrapper] Apache Maven %MAVEN_VERSION% indiriliyor...
    if not exist "%WRAPPER_HOME%" mkdir "%WRAPPER_HOME%"
    powershell -NoProfile -ExecutionPolicy Bypass -Command ^
        "$ProgressPreference = 'SilentlyContinue'; " ^
        "$zip = '%WRAPPER_HOME%\apache-maven-%MAVEN_VERSION%-bin.zip'; " ^
        "Invoke-WebRequest -Uri '%MAVEN_ZIP_URL%' -OutFile $zip; " ^
        "Expand-Archive -Path $zip -DestinationPath '%WRAPPER_HOME%' -Force; " ^
        "Remove-Item $zip -Force"
    if errorlevel 1 (
        echo [Lume Wrapper] HATA: Maven indirilemedi. Internet baglantinizi kontrol edin.
        exit /b 1
    )
)

call "%MVN_CMD%" %*
exit /b %ERRORLEVEL%
