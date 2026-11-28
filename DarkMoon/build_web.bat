@echo off
rem Builds web\darkmoon.jar for the browser version (see index.html and README.md).
rem --release 17 = make class files Java 17 can run (the browser runs Java 17).
cd /d "%~dp0"
set "JAVAC=javac"
set "JAR=jar"
if exist "%~dp0..\..\oracleJdk-27\bin\javac.exe" (
    set "JAVAC=%~dp0..\..\oracleJdk-27\bin\javac.exe"
    set "JAR=%~dp0..\..\oracleJdk-27\bin\jar.exe"
)
if exist "%~dp0..\oracleJdk-27\bin\javac.exe" (
    set "JAVAC=%~dp0..\oracleJdk-27\bin\javac.exe"
    set "JAR=%~dp0..\oracleJdk-27\bin\jar.exe"
)
if exist web\classes rmdir /s /q web\classes
mkdir web\classes
"%JAVAC%" -encoding UTF-8 --release 17 -cp lib\jlayer-1.0.1.jar -d web\classes src\darkmoon\*.java
if errorlevel 1 (
    echo Build failed - see the errors above.
    pause
    exit /b 1
)
"%JAR%" --create --file web\darkmoon.jar --main-class darkmoon.DarkMoon -C web\classes .
rmdir /s /q web\classes
echo Built web\darkmoon.jar. Push it to GitHub to update the web version.
pause
