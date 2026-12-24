@echo off
setlocal
cd /d "%~dp0"
set JAR=target\movie-service-0.0.1-SNAPSHOT.jar
if not exist "%JAR%" (
  echo JAR not found: %JAR%
  echo Run mvn clean package in this folder first.
  exit /b 1
)
start "CinePass Movie 8082" cmd /k java -jar "%JAR%" --server.port=8082
start "CinePass Movie 8085" cmd /k java -jar "%JAR%" --server.port=8085
start "CinePass Movie 8086" cmd /k java -jar "%JAR%" --server.port=8086
echo Started Movie Service launch windows for ports 8082, 8085, and 8086.
endlocal
