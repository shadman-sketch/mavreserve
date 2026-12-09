@echo off
rem Run MavReserves automated tests on Windows.
rem   run-tests.bat                         business-rule checks
rem   run-tests.bat C:\javafx-sdk-21.0.5    give the JavaFX SDK folder
rem   add --ui at the end to also click through every screen
setlocal
cd /d "%~dp0"
set "FX=%PATH_TO_FX%"
if not "%~1"=="" if exist "%~1\" (
  set "FX=%~1"
  shift
)
if "%FX%"=="" for /d %%D in ("%USERPROFILE%\javafx-sdk*" "%USERPROFILE%\Downloads\javafx-sdk*" "%USERPROFILE%\Desktop\javafx-sdk*" "C:\javafx-sdk*") do if exist "%%~D\lib\javafx.controls.jar" set "FX=%%~D"
if exist "%FX%\lib\javafx.controls.jar" set "FX=%FX%\lib"
if not exist "%FX%\javafx.controls.jar" (
  echo JavaFX SDK not found. Run: run-tests.bat C:\path\to\javafx-sdk-21.x.x
  exit /b 1
)
set "DERBY=lib\derby-10.14.2.0.jar"
for %%P in (build\test-classes build\test-data build\ui-tour build\ui-tour-data) do if exist %%P rmdir /s /q %%P
mkdir build\test-classes
javac -encoding UTF-8 -d build\test-classes --module-path "%FX%" --add-modules javafx.controls,javafx.swing -cp "%DERBY%" src\main\java\edu\uta\mavreserve\*.java src\main\java\edu\uta\mavreserve\db\*.java src\main\java\edu\uta\mavreserve\model\*.java src\main\java\edu\uta\mavreserve\service\*.java src\main\java\edu\uta\mavreserve\ui\*.java tests\ServiceTest.java tests\edu\uta\mavreserve\ui\UiTour.java
if errorlevel 1 exit /b 1
xcopy /e /i /q /y "src\main\resources" "build\test-classes" >nul
echo == Business-rule checks
java -cp "build\test-classes;%DERBY%" ServiceTest
if errorlevel 1 exit /b 1
if "%~1"=="--ui" (
  echo == Screen walkthrough ^(screenshots go to build\ui-tour^)
  mkdir build\ui-tour
  java --module-path "%FX%" --add-modules javafx.controls,javafx.swing -cp "build\test-classes;%DERBY%" edu.uta.mavreserve.ui.UiTour
)
endlocal
