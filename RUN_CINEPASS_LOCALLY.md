# Run CinePass locally (Windows)

This package preserves the existing React screens and backend source. It includes a missing Vite `index.html` entry point and aligns the six Maven modules to Spring Boot 4.0.8 / Spring Cloud 2025.1.2.

## 1. Frontend

Open Git Bash or PowerShell in `Frontend/cinepass-frontend` and run:

```bash
npm install
npm run dev
```

Open http://localhost:5173/. Keep this terminal open.

## 2. Database prerequisites

Start MySQL and confirm these databases exist (do not drop or recreate them):

- `cinepass_user`
- `cinepass_movie`
- `cinepass_booking`
- `cinepass_payment`

The supplied service properties currently use MySQL user `root` and password `root`. If your local MySQL credentials differ, update only the corresponding `spring.datasource.username` and `spring.datasource.password` values in each service's `src/main/resources/application.properties`.

## 3. Backend startup order

Use Java 21 and Maven. Open one terminal per module and run `mvn spring-boot:run` from each module directory in this order:

1. `Backend/eureka-server` (port 8761)
2. `Backend/user-service` (port 8081)
3. `Backend/movie-service` (port 8082)
4. `Backend/booking-service` (port 8083)
5. `Backend/payment-service` (port 8084)
6. `Backend/api-gateway` (port 8080)

Wait for each service to finish starting before launching the next. Check http://localhost:8761/ and confirm the service instances appear. The frontend calls the Gateway at http://localhost:8080.

## Important verification note

The project archive was statically inspected and the missing Vite entry point / duplicated Eureka dependency / inconsistent Maven version declarations were corrected. A full end-to-end run against your own MySQL instance could not be performed in this environment. If a service fails, use the FIRST `Caused by:` or `ERROR` in that service's own terminal; a Gateway 503 for `user-service` generally means the User Service did not register with Eureka. Do not run `npm audit fix` or reset/drop any database as a troubleshooting shortcut.
