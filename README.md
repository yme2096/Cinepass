# CinePass — Movie Ticket Booking Platform

CinePass is a movie ticket booking application built with a React + Vite frontend and a Java 21 / Spring Boot microservices backend. It supports user authentication, movie discovery, show and seat selection, booking, simulated payments, booking history, and administrator movie/show management.

This repository contains the existing CinePass project, including the MySQL-backed movie poster upload update.

## Contents

- [Features](#features)
- [Technology stack](#technology-stack)
- [Project structure](#project-structure)
- [Architecture and ports](#architecture-and-ports)
- [Prerequisites](#prerequisites)
- [Database setup](#database-setup)
- [Configure environment variables](#configure-environment-variables)
- [Run the application locally](#run-the-application-locally)
- [Movie poster upload](#movie-poster-upload)
- [API examples](#api-examples)
- [Build commands](#build-commands)
- [Troubleshooting](#troubleshooting)
- [Deployment notes](#deployment-notes)
- [Security notes](#security-notes)
- [Project documentation](#project-documentation)

## Features

### Customer features

- User registration and login with JWT-based authentication.
- Browse movies and view movie details.
- View available shows and select seats.
- Book tickets and use the application's payment simulation.
- View booking history and cancel eligible bookings.

### Administrator features

- Admin dashboard for movie and show management.
- Add, edit, and delete movies.
- Manage theatres/shows using the existing admin functionality.
- Upload a movie poster from the admin movie form.

### Movie poster storage

- Accepted formats: JPG, JPEG, PNG, and WEBP.
- Maximum upload size: 5 MB per image.
- Poster bytes are stored in MySQL in a `MEDIUMBLOB` column, with the content type stored separately.
- Posters are served through `GET /api/movies/{id}/poster`.
- Editing a movie without selecting a new image preserves its existing poster.
- Selecting a replacement image replaces the old poster.
- Deleting a movie deletes the poster with its movie row.
- Movies without a poster can use the frontend fallback image.

## Technology stack

| Area | Technology |
|---|---|
| Frontend | React 19, Vite, JavaScript, CSS |
| Backend | Java 21, Spring Boot, Spring Cloud Gateway |
| Service discovery | Netflix Eureka |
| Database | MySQL 8.x |
| Authentication | JWT |
| Build tools | Maven, npm |

## Project structure

```text
CinePass/
├── Backend/
│   ├── api-gateway/
│   ├── booking-service/
│   ├── eureka-server/
│   ├── movie-service/
│   ├── payment-service/
│   ├── user-service/
│   └── .env.example
├── Frontend/
│   └── cinepass-frontend/
│       ├── src/
│       ├── package.json
│       └── .env.example
├── README.md
├── README_CINEPASS_POSTER_DEPLOYMENT.md
├── RUN_CINEPASS_LOCALLY.md
└── CINEPASS_ADMIN_SETUP.md
```

## Architecture and ports

| Component | Local port | Responsibility |
|---|---:|---|
| API Gateway | 8080 | Public API entry point and routing/security |
| User Service | 8081 | Registration, login, and user data |
| Movie Service | 8082 | Movie CRUD and poster storage/retrieval |
| Booking Service | 8083 | Theatres, shows, seats, and bookings |
| Payment Service | 8084 | Payment simulation |
| Eureka Server | 8761 | Backend service discovery |
| React/Vite frontend | 5173 | Browser-based user and admin interface |

The frontend should call the API Gateway, not individual backend services. In local development, the gateway base URL is `http://localhost:8080`.

## Prerequisites

Install the following software before starting the application:

- Java Development Kit (JDK) 21.
- Apache Maven 3.9 or later.
- Node.js 22 or later and npm.
- MySQL Server 8.x.
- Git.
- A code editor such as Visual Studio Code or IntelliJ IDEA.

Check the installations:

```bash
java -version
mvn -version
node -v
npm -v
git --version
```

## Database setup

The current local configuration expects these four MySQL databases:

```sql
CREATE DATABASE IF NOT EXISTS cinepass_user;
CREATE DATABASE IF NOT EXISTS cinepass_movie;
CREATE DATABASE IF NOT EXISTS cinepass_booking;
CREATE DATABASE IF NOT EXISTS cinepass_payment;
```

If you already have CinePass databases, **do not drop or recreate them**. Back them up before running an updated version. For example:

```bash
mysqldump -u root -p --databases cinepass_user cinepass_movie cinepass_booking cinepass_payment --single-transaction --routines --triggers > cinepass_backup.sql
```

The services use Hibernate `ddl-auto=update`. The Movie Service update is intended to add the nullable poster columns while preserving existing movie rows. To inspect/apply the poster migration manually, select the movie database and check the columns first:

```sql
USE cinepass_movie;
SHOW COLUMNS FROM movies LIKE 'poster_data';
SHOW COLUMNS FROM movies LIKE 'poster_content_type';
```

If a column is missing, add only that missing column:

```sql
ALTER TABLE movies ADD COLUMN poster_data MEDIUMBLOB NULL;
ALTER TABLE movies ADD COLUMN poster_content_type VARCHAR(100) NULL;
```

Do not execute an `ALTER TABLE` for a column that already exists. Never run `DROP DATABASE`, `DROP TABLE`, or destructive schema-reset commands against your existing data.

## Configure environment variables

Example variable files are provided:

- `Backend/.env.example`
- `Frontend/cinepass-frontend/.env.example`

Spring Boot does not automatically load a shared `.env` file just because it exists. Set backend variables in your terminal, IDE run configuration, Docker Compose file, or hosting provider's environment-variable settings.

### Backend variables

| Variable | Used by | Purpose |
|---|---|---|
| `EUREKA_URL` | Eureka clients | Eureka server URL, e.g. `http://localhost:8761/eureka/` |
| `USER_DB_URL` | User Service | JDBC URL for `cinepass_user` |
| `USER_DB_USERNAME` | User Service | MySQL username |
| `USER_DB_PASSWORD` | User Service | MySQL password |
| `JWT_SECRET` | User Service and Gateway | Shared JWT signing secret |
| `MOVIE_DB_URL` | Movie Service | JDBC URL for `cinepass_movie` |
| `MOVIE_DB_USERNAME` | Movie Service | MySQL username |
| `MOVIE_DB_PASSWORD` | Movie Service | MySQL password |
| `BOOKING_DB_URL` | Booking Service | JDBC URL for `cinepass_booking` |
| `BOOKING_DB_USERNAME` | Booking Service | MySQL username |
| `BOOKING_DB_PASSWORD` | Booking Service | MySQL password |
| `PAYMENT_DB_URL` | Payment Service | JDBC URL for `cinepass_payment` |
| `PAYMENT_DB_USERNAME` | Payment Service | MySQL username |
| `PAYMENT_DB_PASSWORD` | Payment Service | MySQL password |
| `CORS_ALLOWED_ORIGINS` | API Gateway | Comma-separated allowed frontend origins |
| `CINEPASS_ADMIN_EMAIL` | User Service | Optional admin bootstrap email, if using the existing bootstrap feature |
| `CINEPASS_ADMIN_PASSWORD` | User Service | Optional admin bootstrap password, if using the existing bootstrap feature |

Example JDBC URL for local development:

```text
jdbc:mysql://localhost:3306/cinepass_movie?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
```

Use the matching database name for each service. For production, use the database provider's TLS-enabled JDBC URL and credentials. Set the same strong, randomly generated `JWT_SECRET` in User Service and API Gateway. Never use the development fallback secret in production.

### Frontend variable

Create `Frontend/cinepass-frontend/.env.local` for local development, or `.env.production` for a production build:

```dotenv
VITE_API_BASE_URL=http://localhost:8080
```

For production, replace the value with the deployed API Gateway HTTPS URL. Vite embeds `VITE_` variables at build time, so rebuild the frontend after changing the value.

## Run the application locally

Open a separate terminal for each backend service. Start MySQL first and make sure the four databases exist.

From the repository root, run the following commands in the listed order.

### 1. Start Eureka Server

```bash
cd Backend/eureka-server
mvn spring-boot:run
```

Eureka dashboard: <http://localhost:8761>

### 2. Start User Service

In a new terminal:

```bash
cd Backend/user-service
mvn spring-boot:run
```

### 3. Start Movie Service

In a new terminal:

```bash
cd Backend/movie-service
mvn spring-boot:run
```

### 4. Start Booking Service

In a new terminal:

```bash
cd Backend/booking-service
mvn spring-boot:run
```

### 5. Start Payment Service

In a new terminal:

```bash
cd Backend/payment-service
mvn spring-boot:run
```

### 6. Start API Gateway

In a new terminal:

```bash
cd Backend/api-gateway
mvn spring-boot:run
```

The API Gateway is available at <http://localhost:8080>.

### 7. Start the React frontend

In another terminal:

```bash
cd Frontend/cinepass-frontend
npm ci
npm run dev
```

Open <http://localhost:5173> in your browser. Use your configured/admin account to access the admin dashboard.

## Movie poster upload

1. Sign in with an administrator account.
2. Open the Admin Dashboard and choose the movie add/edit form.
3. Select a JPG, JPEG, PNG, or WEBP poster (maximum 5 MB).
4. Confirm the preview and save the movie.
5. Open the movie card/details page and verify the poster is displayed.
6. Refresh the browser and verify the poster remains visible.

The poster endpoint is:

```text
GET http://localhost:8080/api/movies/{movieId}/poster
```

The API Gateway is the frontend-facing entry point. Do not expose the Movie Service directly to the public internet in a deployed environment.

## API examples

The examples below use the local API Gateway. Replace `YOUR_ADMIN_JWT` with a valid administrator JWT.

### List movies

```bash
curl http://localhost:8080/api/movies
```

### Download a movie poster

```bash
curl -o movie-poster.jpg http://localhost:8080/api/movies/1/poster
```

### Create a movie with a poster

The multipart field names must match the Movie Service controller. Example:

```bash
curl -X POST http://localhost:8080/api/movies \
  -H "Authorization: Bearer YOUR_ADMIN_JWT" \
  -F "title=Example Film" \
  -F "description=Example description" \
  -F "language=English" \
  -F "duration=120" \
  -F "genre=Drama" \
  -F "poster=@./poster.jpg;type=image/jpeg"
```

### Update movie details and keep the existing poster

```bash
curl -X PUT http://localhost:8080/api/movies/1 \
  -H "Authorization: Bearer YOUR_ADMIN_JWT" \
  -H "Content-Type: application/json" \
  -d '{"title":"Example Film Updated","description":"Updated description","language":"English","duration":121,"genre":"Drama"}'
```

### Replace the poster

```bash
curl -X PUT http://localhost:8080/api/movies/1 \
  -H "Authorization: Bearer YOUR_ADMIN_JWT" \
  -F "title=Example Film Updated" \
  -F "description=Updated description" \
  -F "language=English" \
  -F "duration=121" \
  -F "genre=Drama" \
  -F "poster=@./new-poster.webp;type=image/webp"
```

### Delete a movie

```bash
curl -X DELETE http://localhost:8080/api/movies/1 \
  -H "Authorization: Bearer YOUR_ADMIN_JWT"
```

## Build commands

Build each Spring Boot module from its own directory:

```bash
mvn clean package
```

Build the frontend:

```bash
cd Frontend/cinepass-frontend
npm ci
npm run build
```

The Vite production output is generated in `Frontend/cinepass-frontend/dist/`.

## Troubleshooting

- **Cannot connect to MySQL:** confirm MySQL is running, the database exists, and the JDBC URL/username/password match your local configuration.
- **Service does not register in Eureka:** start Eureka first and check that `EUREKA_URL` points to the reachable Eureka endpoint.
- **Frontend API requests fail:** confirm all required services are running, the Gateway is available on port 8080, and `VITE_API_BASE_URL` points to the Gateway.
- **CORS error:** set `CORS_ALLOWED_ORIGINS` to the exact frontend origin, such as `http://localhost:5173`, then restart the Gateway.
- **Poster upload rejected:** check that the file is JPG/JPEG, PNG, or WEBP and is no larger than 5 MB.
- **Poster does not appear:** check the browser network request to `/api/movies/{id}/poster` and the Movie Service logs.
- **Port already in use:** stop the process using that port or configure a different service port and update dependent URLs.

## Deployment notes

The backend consists of six independently running Java processes (Eureka, API Gateway, and four domain services), plus MySQL and a static frontend. A production deployment therefore needs persistent compute for the Java services and persistent MySQL storage; a fully free, always-on deployment should not be assumed.

General deployment sequence:

1. Deploy MySQL with persistent storage, backups, and private networking. Create the four databases and separate database users where possible.
2. Deploy Eureka on a private network.
3. Deploy User, Movie, Booking, and Payment Services with their database variables and private `EUREKA_URL`.
4. Deploy the API Gateway and expose only this service publicly. Configure `JWT_SECRET` and `CORS_ALLOWED_ORIGINS`.
5. Build and deploy the Vite frontend with `VITE_API_BASE_URL` set to the public HTTPS Gateway URL.
6. Configure HTTPS, health checks, logs, resource limits, monitoring, and database backups.
7. Verify service registration, gateway routes, authentication, movie CRUD, and poster retrieval after deployment.

Possible hosting approaches include Railway, Render, DigitalOcean App Platform, or a VPS running Docker Compose. Review current regional pricing, persistent-volume charges, MySQL costs, sleep/usage limits, and backup options before choosing a provider. The detailed deployment notes and provider caveats are in [README_CINEPASS_POSTER_DEPLOYMENT.md](README_CINEPASS_POSTER_DEPLOYMENT.md).

## Security notes

- Never commit `.env`, `.env.local`, `.env.production`, database passwords, admin passwords, JWT secrets, or production credentials.
- Commit only the provided `.env.example` templates with placeholder values.
- Rotate any credential that has ever been committed or shared publicly.
- Use HTTPS for the frontend and public Gateway in production.
- Keep MySQL and internal microservices private; expose the API Gateway only.
- Use a strong production JWT secret and configure the same value in User Service and Gateway.
- Back up the database before schema changes and test database restores periodically.

## Project documentation

- [README_CINEPASS_POSTER_DEPLOYMENT.md](README_CINEPASS_POSTER_DEPLOYMENT.md) — poster implementation, database migration, API examples, environment variables, deployment and test limitations.
- [RUN_CINEPASS_LOCALLY.md](RUN_CINEPASS_LOCALLY.md) — original local execution notes.
- [CINEPASS_ADMIN_SETUP.md](CINEPASS_ADMIN_SETUP.md) — existing admin setup notes.

## Current verification status

This source archive has been updated for MySQL-backed poster upload. Static source checks were performed, but a complete live integration test was not possible in the packaging environment because Maven/MySQL were unavailable and the frontend dependency installation did not complete there. Run the build and integration checks in your own configured environment before production use; see the deployment document for the detailed test report.

---

# CinePass client-side load balancing (Eureka + Gateway)

This archive's Gateway uses **Spring Cloud Gateway Server MVC** and its `lb(...)` routing filter. The Gateway routes are already defined in `Backend/api-gateway/src/main/java/com/cinepass/gateway/GatewayRoutes.java`; they now use the lower-case Eureka service names (`user-service`, `movie-service`, `booking-service`, `payment-service`). The Gateway includes `spring-cloud-starter-loadbalancer` and the Eureka client dependency. The default Spring Cloud LoadBalancer selection strategy is round-robin.


## Run three Movie Service instances (Windows)

1. Start MySQL and create/configure the existing CinePass databases. For local development, the Movie Service uses the existing `MOVIE_DB_URL`, `MOVIE_DB_USERNAME`, and `MOVIE_DB_PASSWORD` variables (or the current defaults in `application.properties`).
2. Start Eureka Server from `Backend/eureka-server` with `mvn spring-boot:run`.
3. Build Movie Service once from `Backend/movie-service` with `mvn clean package`.
4. Double-click `Backend/movie-service/run-movie-instances.bat`. It opens three command windows on ports **8082**, **8085**, and **8086**. Each process uses the same `movie-service` application name but a unique Eureka instance ID.
5. Start the other services and Gateway as described in the local run instructions. Start the frontend normally.
6. Open <http://localhost:8761> and check that `MOVIE-SERVICE` lists three instances.


## Run three Movie Service instances (Linux/macOS)

From `Backend/movie-service`, run `mvn clean package`, then `./run-movie-instances.sh`. It starts the three processes in the background and writes logs under `Backend/movie-service/logs/`.


## Run an instance manually

From `Backend/movie-service` after building:


```bash
java -jar target/movie-service-0.0.1-SNAPSHOT.jar --server.port=8085
```

Use another port for each additional process. All processes register under the same Eureka service name `movie-service`; their `eureka.instance.instance-id` values include the service name, port, and random suffix. Eureka metadata includes the instance port. Do not use the same port twice.


## Load-balancing demonstration

The frontend and tests should call the Gateway (not the Movie Service ports directly). Movie listing endpoint in this project is `GET /api/movies`:


```bash
curl http://localhost:8080/api/movies
```

Repeat several requests from PowerShell:


```powershell
1..12 | ForEach-Object { curl.exe -s http://localhost:8080/api/movies | Out-Null }
```

Look at the three Movie Service console windows (or Linux/macOS log files). The new request log records the port and instance ID for every Movie Service request. With all three instances registered and healthy, the default LoadBalancer is expected to distribute calls across instances. Distribution is not guaranteed to be perfectly even over a short sample. If an instance is stopped, wait for Eureka's lease/registry update and repeat; it should no longer be selected once Eureka no longer advertises it. Do not interpret startup alone as a successful load-balancing test.


## Eureka and route verification

- Eureka dashboard: <http://localhost:8761>
- Gateway movie route: `GET http://localhost:8080/api/movies` (Gateway routes to `movie-service` through its LoadBalancer filter)
- Gateway auth routes: `/api/auth/**`; user routes: `/api/users/**`; booking routes: `/api/bookings/**`; show routes: `/api/shows/**`; admin routes: `/api/admin/**`; payment routes: `/api/payments/**`.
- Verify `MOVIE-SERVICE` shows three distinct instances with ports 8082, 8085, 8086 in instance metadata/addresses.
- Send multiple requests to the Gateway and confirm the instance port in the Movie Service logs changes.


## Load-balancing test limitations

A live multi-instance/Eureka/Gateway integration test requires Java/Maven, MySQL, and the services running together. The packaging environment may not have these dependencies or services. The request log is diagnostic and does not alter movie API response bodies.
