@echo off
setlocal
set "runtime=%~dp0bin\javaw.exe"
if not exist "%runtime%" set "runtime=%~dp0target\LabEscape\bin\javaw.exe"
if not exist "%runtime%" set "runtime=%~dp0runtime\bin\javaw.exe"
if not exist "%runtime%" (
    echo Build the app with mvn javafx:jlink or run mvn javafx:run.
    pause
    exit /b 1
)
start "" "%runtime%" -m ru.labescape/ru.labescape.ui.Main
