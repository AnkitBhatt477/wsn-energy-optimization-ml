@echo off
REM ============================================================
REM  WSN-ML Framework — Build & Run Script (Windows)
REM  Author: Ankit Bhatt | MCA, Galgotias University
REM ============================================================

echo.
echo   WSN-ML Framework — Build & Run
echo   ================================

REM Check Java is installed
java -version >nul 2>&1
if %errorlevel% neq 0 (
    echo   [ERROR] Java not found. Please install Java 11+ from https://adoptium.net
    pause
    exit /b 1
)

echo.

REM Create bin directory
if not exist bin mkdir bin

REM Compile
echo   [1/2] Compiling source files...
javac -d bin src\*.java
if %errorlevel% neq 0 (
    echo   [ERROR] Compilation failed.
    pause
    exit /b 1
)
echo         Compilation successful.
echo.

REM Run
echo   [2/2] Running simulation...
echo.
java -cp bin Main

echo.
echo   Simulation complete.
pause
