@echo off
setlocal EnableDelayedExpansion
cd /d "%~dp0"
if not exist "out" mkdir "out"
> "fuentes.txt" (
  for /r "src" %%f in (*.java) do (
    set "fuente=%%f"
    echo "!fuente:\=/!"
  )
)
javac --release 17 -encoding UTF-8 -d "out" @fuentes.txt
if errorlevel 1 (
  echo No se pudo compilar. Revisa el error anterior y usa JDK 17 o superior.
  if /I not "%~1"=="--compilar" pause
  exit /b 1
)
del "fuentes.txt"
if /I "%~1"=="--compilar" exit /b 0
java -cp "out;." Main
pause
