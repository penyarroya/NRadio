param(
    [string]$Mensaje = "chore: actualizacion automatica NRadio"
)

$ErrorActionPreference = "Stop"
Write-Host "=== 1. COMPILANDO DEBUG Y RELEASE ===" -ForegroundColor Cyan
.\gradlew installDebug assembleRelease

# Leer versionName actual de app/build.gradle.kts
$gTxt = [System.IO.File]::ReadAllText("$PWD\app\build.gradle.kts")
$ver = if ($gTxt -match 'versionName\s*=\s*"([^"]+)"') { $Matches[1] } else { "latest" }
$apkDest = "$PWD\app\build\outputs\apk\release\NRadio-v$ver.apk"
Copy-Item -Path "$PWD\app\build\outputs\apk\release\app-release.apk" -Destination $apkDest -Force
Write-Host "[OK] APK generado: $apkDest" -ForegroundColor Green

Write-Host "=== 2. SUBIENDO CAMBIOS A GITHUB ===" -ForegroundColor Cyan
git add .
$cambios = git status --porcelain
if ($cambios) {
    git commit -m "$Mensaje (v$ver)"
    git push origin main
    Write-Host "[OK] Cambios subidos a GitHub (penyarroya/NRadio) en rama main." -ForegroundColor Green
} else {
    Write-Host "[INFO] No habia cambios nuevos que subir." -ForegroundColor Yellow
}