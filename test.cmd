@echo off
setlocal
cd /d "%~dp0"
call build.cmd
if errorlevel 1 exit /b 1
set /p CK_CLASSES=<build\classpath.txt
if not exist build\tests mkdir build\tests
javac -encoding UTF-8 --release 17 -cp "%CK_CLASSES%" -d build\tests tests\*.java
if errorlevel 1 exit /b 1
java --add-modules jdk.httpserver -cp "%CK_CLASSES%;build\tests" EditorTest %*
if errorlevel 1 exit /b 1
java --add-modules jdk.httpserver -cp "%CK_CLASSES%;build\tests" ExpandedTest %*
if errorlevel 1 exit /b 1
java --add-modules jdk.httpserver -cp "%CK_CLASSES%;build\tests" PetTest %*
if errorlevel 1 exit /b 1
java --add-modules jdk.httpserver -cp "%CK_CLASSES%;build\tests" InventorySessionTest
if errorlevel 1 exit /b 1
java --add-modules jdk.httpserver -cp "%CK_CLASSES%;build\tests" ReleaseTest
exit /b %errorlevel%
