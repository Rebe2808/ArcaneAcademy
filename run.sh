#!/bin/sh
# Compila y ejecuta el juego (requiere JDK 17 o superior).
set -eu
cd "$(dirname "$0")"
mkdir -p out
trap 'rm -f fuentes.txt' EXIT
find src -name '*.java' -exec printf '"%s"\n' {} \; > fuentes.txt
javac --release 17 -encoding UTF-8 -d out @fuentes.txt
if [ "${1:-}" = "--compilar" ]; then exit 0; fi
java -cp "out:." Main
