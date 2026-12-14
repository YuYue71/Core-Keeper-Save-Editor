@echo off
setlocal
cd /d "%~dp0"
if exist "Releases\v3.0.1\CoreKeeperEditor\CoreKeeperEditor.exe" (
  start "" "%~dp0Releases\v3.0.1\CoreKeeperEditor\CoreKeeperEditor.exe"
  exit /b 0
)
call "%~dp0start.cmd"
