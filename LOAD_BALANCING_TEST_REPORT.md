# CinePass Load Balancing Verification Report

## Source inspection
- Uploaded archive: `CinePass_GitHub_Ready.zip`
- Existing modules: API Gateway, Eureka Server, User Service, Movie Service, Booking Service, Payment Service, React/Vite frontend.
- Java version configured: 21.
- Spring Boot parent configured in all six backend modules: 4.0.8.
- Spring Cloud BOM configured in all six backend modules: 2025.1.2.
- Gateway uses Spring Cloud Gateway Server MVC and existing `lb(...)` routing filters.
- Gateway POM already includes `spring-cloud-starter-loadbalancer` and Eureka Client.
- Existing service names: `user-service`, `movie-service`, `booking-service`, `payment-service`.
- Existing Movie Service listing endpoint: `GET /api/movies`.

## Changes in this package
- Eureka clients now define an instance ID using service name, server port, and random suffix, plus instance-port metadata, to distinguish multiple processes.
- Existing Gateway `lb(...)` filter routes were preserved and service IDs normalized to lower case.
- Added a Movie Service request log filter that reports the listening port and Eureka instance ID without modifying response payloads.
- Added Windows and Linux/macOS launch scripts for Movie Service ports 8082, 8085, and 8086.
- Added load-balancing execution instructions to the main README.


## Tests run in the packaging environment
- ZIP inventory/extraction: passed (source archive opened and extracted).
- Source/config inspection: completed.
- XML syntax validation for all six Maven POM files: **passed** (parsed successfully).
- Source-level checks for five Eureka client instance-ID settings: **passed**.
- Source-level checks for Gateway load-balanced service IDs: **passed**.
- Maven build: **not run** — Maven executable is unavailable in the packaging environment.
- Live Eureka/Gateway multi-instance test: **not run** — Maven and a running MySQL/Eureka stack are not available here.
- Frontend production build: **not completed** — `npm ci` timed out while installing dependencies in this environment; therefore `npm run build` could not be validated.

## Required local verification
Run Maven package builds in each backend folder and `npm ci && npm run build` in the frontend folder on your Windows machine. Start Eureka, the services, Gateway, then the three Movie Service instances. Confirm three `MOVIE-SERVICE` entries in Eureka and send repeated requests through `http://localhost:8080/api/movies`; verify that Movie Service logs show multiple ports. A successful source build or service startup alone does not prove request distribution.
