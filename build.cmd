@echo off
setlocal
cd /d "%~dp0"
if not exist ".maven" mkdir ".maven"
if not exist "tools\apache-maven-3.9.9\bin\mvn.cmd" (
  echo Maven not found: tools\apache-maven-3.9.9\bin\mvn.cmd
  exit /b 1
)
echo Building project. Log: %CD%\.maven\build.log
call "tools\apache-maven-3.9.9\bin\mvn.cmd" "-Dmaven.repo.local=%CD%\.maven\repository" -U -B clean verify > ".maven\build.log" 2>&1
set "DEMO_BUILD_EXIT=%ERRORLEVEL%"
type ".maven\build.log"
exit /b %DEMO_BUILD_EXIT%
