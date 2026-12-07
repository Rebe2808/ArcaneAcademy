@echo off
setlocal
cd /d "%~dp0"
if not exist "out" mkdir "out"
> "fuentes.txt" (
  for /r "src" %%f in (*.java) do echo "%%f"
)
javac --release 17 -encoding UTF-8 -d "out" @fuentes.txt
if errorlevel 1 (
  echo No se pudo compilar. Revisa el error anterior y usa JDK 17 o superior.
  pause
  exit /b 1
)
del "fuentes.txt"
java -cp "out;." Main
pause
