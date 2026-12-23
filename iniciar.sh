#!/usr/bin/env bash
# Inicia SystemOPA pidiendo la clave de MySQL (no queda guardada en ningún archivo).
read -r -s -p "Clave de MySQL: " DB_PASSWORD; echo
export DB_PASSWORD
./gradlew bootRun
