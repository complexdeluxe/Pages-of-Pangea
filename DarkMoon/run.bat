@echo off
rem Builds and runs Dark Moon. Uses the JDK in ..\oracleJdk-27 or ..\..\oracleJdk-27 if it is there, otherwise Java on your PATH.
cd /d "%~dp0"
set "JAVAC=javac"
set "JAVA=java"
if exist "%~dp0..\..\oracleJdk-27\bin\javac.exe" (
    set "JAVAC=%~dp0..\..\oracleJdk-27\bin\javac.exe"
    set "JAVA=%~dp0..\..\oracleJdk-27\bin\java.exe"
)
if exist "%~dp0..\oracleJdk-27\bin\javac.exe" (
    set "JAVAC=%~dp0..\oracleJdk-27\bin\javac.exe"
    set "JAVA=%~dp0..\oracleJdk-27\bin\java.exe"
)
if not exist out mkdir out
"%JAVAC%" -encoding UTF-8 -cp lib\jlayer-1.0.1.jar -d out src\darkmoon\*.java
if errorlevel 1 (
    echo.
    echo Build failed - see the errors above.
    pause
    exit /b 1
)
"%JAVA%" -cp "out;lib\jlayer-1.0.1.jar" darkmoon.DarkMoon
