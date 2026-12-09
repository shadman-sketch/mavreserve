@echo off
rem Build and run MavReserve on Windows.
rem
rem   run.bat                                   finds a JavaFX SDK in your user or Downloads folder
rem   run.bat C:\javafx-sdk-21.0.5              or give the SDK folder yourself
rem   run.bat --reset                           wipe the data and reload the demo bookings
rem
rem Needs: a JDK (17 or newer) and the JavaFX SDK (21 recommended). See README.md.
setlocal
cd /d "%~dp0"

set "FX=%PATH_TO_FX%"
if not "%~1"=="" if exist "%~1\" (
  set "FX=%~1"
  shift
)
if "%FX%"=="" for /d %%D in ("%USERPROFILE%\javafx-sdk*" "%USERPROFILE%\Downloads\javafx-sdk*" "%USERPROFILE%\Desktop\javafx-sdk*" "C:\javafx-sdk*" "C:\Program Files\javafx-sdk*") do if exist "%%~D\lib\javafx.controls.jar" set "FX=%%~D"
if exist "%FX%\lib\javafx.controls.jar" set "FX=%FX%\lib"
if not exist "%FX%\javafx.controls.jar" (
  echo JavaFX SDK not found.
  echo Download it from https://gluonhq.com/products/javafx/ ^(SDK, Windows x64^), unzip it,
  echo then run:  run.bat C:\path\to\javafx-sdk-21.x.x
  pause
  exit /b 1
)
where javac >nul 2>nul
if errorlevel 1 (
  echo javac not found. Install a JDK 17 or newer, for example from https://adoptium.net, and try again.
  pause
  exit /b 1
)

set "DERBY=lib\derby-10.14.2.0.jar"
echo Using JavaFX from %FX%
if exist build rmdir /s /q build
mkdir build\classes
javac -encoding UTF-8 -d build\classes --module-path "%FX%" --add-modules javafx.controls -cp "%DERBY%" src\main\java\edu\uta\mavreserve\*.java src\main\java\edu\uta\mavreserve\db\*.java src\main\java\edu\uta\mavreserve\model\*.java src\main\java\edu\uta\mavreserve\service\*.java src\main\java\edu\uta\mavreserve\ui\*.java
if errorlevel 1 (
  pause
  exit /b 1
)
xcopy /e /i /q /y "src\main\resources" "build\classes" >nul
echo Starting MavReserve...
java --module-path "%FX%" --add-modules javafx.controls -cp "build\classes;%DERBY%" edu.uta.mavreserve.Main %1 %2
endlocal
