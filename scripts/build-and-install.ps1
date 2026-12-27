param(
    [string]$ApkPath = "app\build\outputs\apk\debug\app-debug.apk",
    [switch]$SkipBuild
)

$ErrorActionPreference = "Stop"

if (-not $SkipBuild) {
    if (Test-Path ".\gradlew.bat") {
        Write-Host "Compilando APK (armeabi-v7a) con gradlew.bat..." -ForegroundColor Cyan
        .\gradlew.bat testDebugUnitTest assembleDebug
    } elseif (Get-Command gradle -ErrorAction SilentlyContinue) {
        Write-Host "Compilando APK (armeabi-v7a) con gradle..." -ForegroundColor Cyan
        gradle testDebugUnitTest assembleDebug
    } else {
        Write-Error "No se encontró gradlew.bat ni gradle en PATH. Instalá JDK 17 + Android SDK o descargá el APK desde GitHub Actions."
        exit 1
    }
}

if (-not (Test-Path $ApkPath)) {
    Write-Error "No se encontró el APK en: $ApkPath"
    exit 1
}

if (-not (Get-Command adb -ErrorAction SilentlyContinue)) {
    Write-Error "No se encontró adb en PATH."
    exit 1
}

Write-Host "Dispositivos ADB conectados:" -ForegroundColor Cyan
adb devices

Write-Host "Instalando $ApkPath..." -ForegroundColor Green
adb install -r $ApkPath

Write-Host "Instalación completada. Para subir listas locales (.m3u / .m3u8):" -ForegroundColor Yellow
Write-Host "  adb push mi_lista.m3u /sdcard/Android/data/com.simpleiptv.tv/files/playlists/"
