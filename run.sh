#!/bin/sh
# Compila y ejecuta el juego (requiere JDK 17 o superior).
cd "$(dirname "$0")"
mkdir -p out
javac -encoding UTF-8 -d out $(find src -name '*.java') && java -cp out Main
