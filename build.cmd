@echo off
setlocal
cd /d "%~dp0"
if not exist build mkdir build
set "CK_CLASSES=build\classes-%RANDOM%-%RANDOM%"
mkdir "%CK_CLASSES%"
where javac >nul 2>nul
if errorlevel 1 (
  echo Java 17 JDK is required to build this project.
  exit /b 1
)
javac -encoding UTF-8 --release 17 --add-modules jdk.httpserver -d "%CK_CLASSES%" src\*.java
if errorlevel 1 exit /b 1
jar --create --file CoreKeeperEditor.jar --main-class Main -C "%CK_CLASSES%" .
if errorlevel 1 exit /b 1
>build\classpath.txt echo %CK_CLASSES%
exit /b %errorlevel%
