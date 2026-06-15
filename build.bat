@echo off
REM Compile every .java file under src\ and test\ into the out\ folder.
REM Paths are quoted individually so a space in the folder name is handled.
setlocal enabledelayedexpansion
if not exist out mkdir out
set "SOURCES="
for /r src %%f in (*.java) do set SOURCES=!SOURCES! "%%f"
for /r test %%f in (*.java) do set SOURCES=!SOURCES! "%%f"
javac -d out !SOURCES!
if errorlevel 1 (
  echo Build FAILED.
) else (
  echo Build complete. Try:  run examples\tour.lum
)
endlocal
