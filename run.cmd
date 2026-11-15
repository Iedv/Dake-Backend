@echo off
setlocal
cd /d "%~dp0"
if not exist "tools\apache-maven-3.9.9\bin\mvn.cmd" (
  echo Maven not found: tools\apache-maven-3.9.9\bin\mvn.cmd
  exit /b 1
)
call "tools\apache-maven-3.9.9\bin\mvn.cmd" "-Dmaven.repo.local=%CD%\.maven\repository" -B spring-boot:run
exit /b %ERRORLEVEL%
