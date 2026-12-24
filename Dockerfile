FROM node:22-bookworm AS web
WORKDIR /app
COPY Frontend/cinepass-frontend/ ./
RUN npm ci --no-audit --no-fund && npm run build
WORKDIR /source
COPY Backend/ Backend/
COPY deploy/ deploy/
RUN python3 deploy/assemble.py
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY --from=web /source/combined/ .
COPY --from=web /app/dist/ src/main/resources/static/
RUN mvn -B -ntp package -DskipTests
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
USER 10001
ENTRYPOINT ["java","-XX:TieredStopAtLevel=1","-Xmx205m","-Xss512k","-XX:+UseSerialGC","-XX:ActiveProcessorCount=2","-Duser.timezone=Asia/Kolkata","-jar","app.jar"]
