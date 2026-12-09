@echo off
chcp 65001 >nul
cd /d "%~dp0"
echo === Aurora build ===
echo.
echo [1/2] Proverka Java...
java -version 2>&1
if errorlevel 1 (
  echo.
  echo OSHIBKA: Java ne naydena. Ustanovite JDK 21 ^(Temurin 21^) i perezapustite komp'yuter.
  echo https://adoptium.net/
  pause
  exit /b 1
)
echo.
echo [2/2] Sborka ^(pervyy raz dolgo, ne zakryvayte okno^)...
call gradlew.bat build --console=plain > build-log.txt 2>&1
set RESULT=%errorlevel%
type build-log.txt
echo.
if "%RESULT%"=="0" (
  echo ===== GOTOVO. Fayl: build\libs\aurora-client-1.0.0.jar =====
) else (
  echo ===== OSHIBKA SBORKI. Polnyy log sohranen v build-log.txt - otpravte ego mne =====
)
pause
