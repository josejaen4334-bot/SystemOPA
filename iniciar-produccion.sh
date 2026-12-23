#!/usr/bin/env bash
read -r -s -p "Clave de MySQL: " DB_PASSWORD; echo
export DB_PASSWORD SPRING_PROFILES_ACTIVE=prod
./gradlew bootRun
