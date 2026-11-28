# CinePass — MySQL poster upload update

This update is based on the supplied `cinepass_work/` source tree. It keeps the existing React/Vite frontend and Spring Boot microservices.

## Actual project layout

- `Backend/api-gateway` — port 8080
- `Backend/user-service` — port 8081 (`com.cinepass.user`)
- `Backend/movie-service` — port 8082 (`com.cinepass.movie`)
- `Backend/booking-service` — port 8083
- `Backend/payment-service` — port 8084
- `Backend/eureka-server` — port 8761
- `Frontend/cinepass-frontend` — React 19 + Vite

## Poster feature

- Admin movie create/edit accepts JPG/JPEG, PNG, WEBP up to 5 MiB.
- The Movie Service validates declared MIME type and file signature and stores bytes in `movies.poster_data` (`MEDIUMBLOB`) plus `poster_content_type`.
- `GET /api/movies/{id}/poster` streams the saved image with its media type.
- Movie JSON exposes a small `posterUrl` property, not the image bytes.
- Editing with no replacement file keeps the existing poster; uploading another file replaces it. Deleting a movie deletes its poster with the row.
- Existing JSON create/update endpoints remain supported.

## Back up MySQL before upgrading

Do this before starting the updated services. Replace `root` and database names with your own values as appropriate:

```bash
mysqldump -u root -p --databases cinepass_movie cinepass_user cinepass_booking cinepass_payment --single-transaction --routines --triggers > cinepass_backup_$(date +%F).sql
```

Keep the dump somewhere separate from the project. Test restoring it to a separate database before relying on it. Do not drop or recreate any database.

## Database migration

The Movie Service uses `spring.jpa.hibernate.ddl-auto=update`, which is already the project's schema strategy. Hibernate should add the two nullable poster columns while retaining existing movie rows. For a controlled/manual migration, first inspect the table:

```sql
USE cinepass_movie;
SHOW COLUMNS FROM movies LIKE 'poster_data';
SHOW COLUMNS FROM movies LIKE 'poster_content_type';
```

Only add whichever column is missing:

```sql
ALTER TABLE movies ADD COLUMN poster_data MEDIUMBLOB NULL;
ALTER TABLE movies ADD COLUMN poster_content_type VARCHAR(100) NULL;
```

Run each `ALTER` only if that column is absent. The SQL is intentionally non-destructive; it does not drop, reset, or rewrite existing records. Existing movies simply have no poster until an admin uploads one.

## Run locally (Windows PowerShell)

Requirements: Java 21, Maven 3.9+, Node.js 22+, npm, and MySQL 8.x.

1. Start MySQL. Ensure these existing databases are present: `cinepass_user`, `cinepass_movie`, `cinepass_booking`, `cinepass_payment`.
2. Back up the databases and apply/check the migration above.
3. In separate terminals, start the services in this order from each module directory:

```powershell
mvn spring-boot:run
```

Order: `Backend/eureka-server`, `Backend/user-service`, `Backend/movie-service`, `Backend/booking-service`, `Backend/payment-service`, then `Backend/api-gateway`.

4. Confirm Eureka at `http://localhost:8761/` and the gateway at `http://localhost:8080`.
5. Start the frontend:

```powershell
cd Frontend/cinepass-frontend
npm ci
npm run dev
```

Open `http://localhost:5173`.

Default local DB settings are `root` / `root` in the original project configuration. Prefer environment variables below instead of committing credentials. Change the credentials to match your own MySQL setup.

## Environment variables

The checked-in defaults are for local development only. Set these in the hosting provider's secret/environment-variable dashboard; never commit production passwords or JWT secrets.

### Frontend (`Frontend/cinepass-frontend/.env.production`)

```dotenv
VITE_API_BASE_URL=https://your-api.example.com
```

Vite embeds this value at build time. Rebuild the frontend after changing it.

### Backend services

| Service | Environment variables |
|---|---|
| All Eureka clients | `EUREKA_URL` (e.g. `http://eureka-server:8761/eureka/`) |
| User Service | `USER_DB_URL`, `USER_DB_USERNAME`, `USER_DB_PASSWORD`, `JWT_SECRET` |
| Movie Service | `MOVIE_DB_URL`, `MOVIE_DB_USERNAME`, `MOVIE_DB_PASSWORD` |
| Booking Service | `BOOKING_DB_URL`, `BOOKING_DB_USERNAME`, `BOOKING_DB_PASSWORD` |
| Payment Service | `PAYMENT_DB_URL`, `PAYMENT_DB_USERNAME`, `PAYMENT_DB_PASSWORD` |
| API Gateway | `EUREKA_URL`, `JWT_SECRET`, `CORS_ALLOWED_ORIGINS` |

Database URL example:
`jdbc:mysql://mysql-host:3306/cinepass_movie?useSSL=true&serverTimezone=UTC`

Use a long random JWT secret (at least 32 random bytes), identical in the User Service and Gateway. Do not use the repository's local-development fallback secret in production. `CORS_ALLOWED_ORIGINS` is a comma-separated list of exact HTTPS frontend origins, without a trailing slash.

## API checks

Use the API Gateway base URL. Movie reads and poster retrieval are public in the existing Gateway security policy; create/update/delete require an ADMIN JWT.

Create with poster:

```bash
curl -X POST "http://localhost:8080/api/movies" \
  -H "Authorization: Bearer YOUR_ADMIN_JWT" \
  -F "title=Example Film" \
  -F "description=Example description" \
  -F "language=English" \
  -F "duration=120" \
  -F "genre=Drama" \
  -F "poster=@./poster.jpg;type=image/jpeg"
```

Read movie JSON and poster:

```bash
curl "http://localhost:8080/api/movies"
curl -o saved-poster.jpg "http://localhost:8080/api/movies/1/poster"
```

Update metadata only (keeps the current poster):

```bash
curl -X PUT "http://localhost:8080/api/movies/1" \
  -H "Authorization: Bearer YOUR_ADMIN_JWT" \
  -H "Content-Type: application/json" \
  -d '{"title":"Example Film Updated","description":"Updated description","language":"English","duration":121,"genre":"Drama"}'
```

Replace poster and update metadata:

```bash
curl -X PUT "http://localhost:8080/api/movies/1" \
  -H "Authorization: Bearer YOUR_ADMIN_JWT" \
  -F "title=Example Film Updated" -F "description=Updated description" \
  -F "language=English" -F "duration=121" -F "genre=Drama" \
  -F "poster=@./new-poster.webp;type=image/webp"
```

Delete (also deletes poster bytes because they are stored in the same row):

```bash
curl -X DELETE "http://localhost:8080/api/movies/1" \
  -H "Authorization: Bearer YOUR_ADMIN_JWT"
```

## Online deployment

This is a six-process backend (Eureka, Gateway, and four domain services) plus a static frontend and four MySQL schemas. It is not a realistic always-on, fully-free deployment: the Java services need persistent compute, and MySQL needs persistent storage and backups.

1. Build each Spring Boot module as a Docker image (Java 21). Run Eureka as a private service first, then the four domain services, then Gateway. Set each service's `EUREKA_URL` to the private Eureka URL. Configure the gateway as the only public backend entry point.
2. Provision MySQL 8 with persistent storage and backups. Create the four schemas and separate least-privilege DB users, then set each service's JDBC URL and credentials through secrets. Keep MySQL private; do not expose port 3306 publicly.
3. Deploy the Vite frontend as a static site. Set `VITE_API_BASE_URL` to the public HTTPS Gateway URL before building.
4. Set `CORS_ALLOWED_ORIGINS` to the deployed frontend origin. Terminate TLS at the provider's HTTPS ingress, use HTTPS for the frontend and API, and configure the database connection with TLS where supported.
5. Set health checks, logs, memory limits, backups, and alerts. Verify Eureka registrations and gateway routing after deployment. Use a private network for Eureka and all internal service traffic.

### Hosting options (verify the final quote/region before provisioning)

- **Railway:** can run Dockerized Java services and a self-hosted MySQL container with a persistent volume. Billing is usage-based; the current plan starts with a $5/month Hobby minimum/credit, and compute/storage/network usage can add to it. It is not a permanent free tier. See [Railway platform comparison](https://docs.railway.com/platform/compare-to-render).
- **Render:** supports Java through Docker. Its free web instances sleep after 15 minutes idle and have limited memory; they are not suitable for an always-on six-service production deployment. MySQL is self-hosted as a paid private service with a persistent disk; current published starting prices are $7/month for a small private service plus $0.25/GB/month disk. See [Render Java hosting](https://render.com/hosting/java) and [Render MySQL hosting](https://render.com/hosting/mysql).
- **DigitalOcean:** App Platform supports containerized services (paid container instances currently start at $5/month) and free static sites, but its app filesystem is ephemeral. Use a separate managed MySQL offering or a Droplet with persistent disk; a Droplet means you operate MySQL, backups, upgrades, firewall, and monitoring yourself. See [App Platform pricing](https://www.digitalocean.com/pricing/app-platform).

For a student/demo deployment, a small VPS with Docker Compose and a managed or separately backed-up MySQL instance can be simpler than paying for six independent always-on app instances, but it requires Linux/server administration. Budget for all services and DB separately; no provider quote is a guaranteed total.

## Testing report for this packaged update

- Source inspection: completed; actual packages, controller, entity, repository, admin form, poster rendering helper, API client, Gateway routes/security, and properties were inspected.
- Static implementation checks: performed on the changed source and project paths.
- Java compilation / Movie Service startup / MySQL CRUD integration: **not run**. Maven is not installed in this execution environment, and no MySQL server or project credentials were supplied.
- Frontend production build: **not run successfully**. The ZIP's `node_modules` was incomplete/platform-specific (`vite` executable missing); `npm ci` did not complete in the available execution window. Run `npm ci && npm run build` on a networked Node.js 22 environment.
- Gateway/Eureka end-to-end routing: **not run** because the backend services and MySQL could not be started here.

Do not treat the unavailable integration tests as passing. After local setup, follow the API checks above and verify the image still loads after restarting Movie Service.
