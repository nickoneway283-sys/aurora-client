@echo off
call gradlew.bat --no-daemon build
if errorlevel 1 exit /b %errorlevel%
echo JAR: build\libs\open-visual-*.jar
