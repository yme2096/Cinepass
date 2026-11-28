# CinePass – Admin Dashboard and CRUD Extension

This update extends the existing CinePass microservices project. It keeps the existing React/Vite frontend and Spring Boot services.

## Admin dashboard features

- Movies: create, list, edit and delete movies.
- Shows: create, list, edit and delete shows; a new show automatically receives `AVAILABLE` seats based on the selected screen capacity.
- Theatres: create, list, edit and delete theatres (deletion is blocked while screens exist).
- Screens: create, list, edit and delete screens (deletion is blocked while shows use the screen).
- Bookings: view all customer bookings and their statuses.
- Security: JWT role claim is read by the API Gateway. `/api/admin/**` and movie write operations require `ROLE_ADMIN`; normal movie/show browsing remains public.

A show with existing bookings cannot be edited or deleted, to avoid orphaning paid bookings/seats. Cancel/refund those bookings through the appropriate workflow first.

## 1. Start services

Start MySQL, then start the services in this order:

1. Eureka Server – `8761`
2. User Service – `8081`
3. Movie Service – `8082`
4. Booking Service – `8083`
5. Payment Service – `8084`
6. API Gateway – `8080`
7. Frontend – `5173`

Open Eureka at `http://localhost:8761` and confirm all services are registered.

## 2. Create the first admin account

The User Service has an optional admin bootstrap. In Eclipse:

1. Right-click `user-service` → **Run As → Run Configurations**.
2. Select the User Service Spring Boot launch configuration.
3. Open the **Environment** tab.
4. Add these variables (choose your own strong password):

   - `CINEPASS_ADMIN_EMAIL` = `admin@cinepass.local`
   - `CINEPASS_ADMIN_PASSWORD` = `Choose-A-Strong-Password-Here`

5. Apply and restart User Service.

On startup, the service creates this account with role `ADMIN`. If that email already exists, it promotes the existing account to `ADMIN` and retains its existing password. Use a new email if you want a new admin login.

Do not put a real password in source code or commit it to GitHub. Configure these variables only in your local run configuration.

## 3. Open the dashboard

1. Start the frontend with `npm run dev`.
2. Open `http://localhost:5173`.
3. Log in using the configured admin email and password.
4. The **Admin Dashboard** navigation item appears after the user profile endpoint returns role `ADMIN`.

If the dashboard does not appear, log out and log in again after restarting User Service. The browser stores the JWT, so a new login is needed after changing a user's role.

## 4. Admin workflow

Recommended order:

1. Add a theatre.
2. Add one or more screens to that theatre and set the seat capacity.
3. Add movies.
4. Create shows by selecting a movie, screen, date, start time and ticket price.
5. The backend creates seats `1` through `totalSeats` with status `AVAILABLE`.
6. Users can select the new movie/date/show and book seats.

## 5. API endpoints

All requests go through `http://localhost:8080`. Send the admin JWT as:

`Authorization: Bearer <admin-jwt>`

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/movies` | List movies |
| POST | `/api/movies` | Add movie (ADMIN) |
| PUT | `/api/movies/{id}` | Edit movie (ADMIN) |
| DELETE | `/api/movies/{id}` | Delete movie (ADMIN) |
| GET | `/api/admin/shows` | List shows (ADMIN) |
| POST | `/api/admin/shows` | Create show and seats (ADMIN) |
| PUT | `/api/admin/shows/{id}` | Edit show (ADMIN) |
| DELETE | `/api/admin/shows/{id}` | Delete show and seats (ADMIN) |
| GET/POST | `/api/admin/theatres` | List/add theatres (ADMIN) |
| PUT/DELETE | `/api/admin/theatres/{id}` | Edit/delete theatre (ADMIN) |
| GET/POST | `/api/admin/screens` | List/add screens (ADMIN) |
| PUT/DELETE | `/api/admin/screens/{id}` | Edit/delete screen (ADMIN) |
| GET | `/api/admin/bookings` | View all bookings (ADMIN) |

### Example create-show JSON

```json
{
  "movieId": 1,
  "screenId": 1,
  "showDate": "2026-11-01",
  "startTime": "18:30:00",
  "price": 180
}
```

### Example add-movie JSON

```json
{
  "title": "Sample Movie",
  "description": "A sample movie description",
  "language": "English",
  "duration": 120,
  "genre": "Drama"
}
```

## 6. Load-balancing demonstration

The API Gateway routes to Eureka service IDs using Spring Cloud LoadBalancer (`lb("MOVIE-SERVICE")`, `lb("BOOKING-SERVICE")`, etc.). To demonstrate actual distribution, run two Movie Service instances with the same `spring.application.name=movie-service` and different ports (for example `8082` and `8085`), both registered in Eureka. Send repeated `GET http://localhost:8080/api/movies` requests through the Gateway. Eureka should show both instances.

## Notes

- The Gateway and User Service must use the same JWT signing secret.
- Admin authorization is enforced at the API Gateway. Do not expose the internal service ports directly to the public internet; in a production deployment, also secure service-to-service traffic and add service-level authorization.
- The existing booking and payment flows have been retained. This update does not add a real payment provider integration.
