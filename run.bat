@echo off
rem build and run TokenTally AI (windows)
rem   run.bat cli [member]   menu on the saved data, member = nishan, abhinav, shrijana, aakriti or khem
rem   run.bat web            web page on http://localhost:8080
rem   run.bat check          build everything and run the build check
cd /d "%~dp0"
if "%1"=="cli" goto cli
if "%1"=="web" goto web
if "%1"=="check" goto check
echo use: run.bat cli [member] ^| web ^| check
exit /b 1

:cli
call mvnw.cmd -q package
if errorlevel 1 exit /b 1
cd cli
java -cp ..\core\target\classes;target\classes tokentally.app.TokenTallyApp ..\data %2
exit /b %errorlevel%

:web
call mvnw.cmd -q package
if errorlevel 1 exit /b 1
cd api
java -jar target\tokentally-api-1.0.jar
exit /b %errorlevel%

:check
call mvnw.cmd -q verify
exit /b %errorlevel%
