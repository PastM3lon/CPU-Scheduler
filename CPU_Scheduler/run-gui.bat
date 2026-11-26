@echo off
setlocal
cd /d "%~dp0"

if not exist build mkdir build

echo Compiling CPU Scheduling Simulator...
javac -encoding UTF-8 -d build *.java
if errorlevel 1 (
  echo.
  echo Compilation failed. Please make sure a JDK 17 or later is installed and on PATH.
  pause
  exit /b 1
)

echo Starting GUI...
java -cp build SchedulerGUI
endlocal
