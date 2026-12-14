@echo off
setlocal
cd /d "%~dp0"
set "CK_JAVA=java"
if exist "runtime\bin\java.exe" set "CK_JAVA=%~dp0runtime\bin\java.exe"
if not exist CoreKeeperEditor.jar (
  call build.cmd
  if errorlevel 1 (
    pause
    exit /b 1
  )
)
"%CK_JAVA%" --add-modules jdk.httpserver -jar CoreKeeperEditor.jar --home "%~dp0."
if errorlevel 1 pause
