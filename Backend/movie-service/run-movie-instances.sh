#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
JAR="target/movie-service-0.0.1-SNAPSHOT.jar"
if [[ ! -f "$JAR" ]]; then
  echo "JAR not found: $JAR" >&2
  echo "Run mvn clean package in this folder first." >&2
  exit 1
fi
mkdir -p logs
for port in 8082 8085 8086; do
  nohup java -jar "$JAR" --server.port="$port" >"logs/movie-service-$port.log" 2>&1 &
  echo "Started Movie Service port $port (PID $!)"
done
