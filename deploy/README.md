# CinePass demo

The root Dockerfile builds the React UI and packages four business modules in a single Java 21 process. The standalone MySQL services, gateway and Eureka remain available separately. Set JWT_SECRET and the MySQL passwords in your local environment before using the separate services.

The hosted demo uses SPRING_PROFILES_ACTIVE=temporary with H2 in memory. Restarts clear all data. Payments are simulated. Admin bootstrap is disabled unless configured. Use synthetic data only. Sample shows use the first three dates starting at initial seeding, in India time.

For persistent storage, omit the temporary profile and configure DB_URL (PostgreSQL JDBC URL with TLS), DB_USER, DB_PASSWORD and a unique random JWT_SECRET of at least 32 bytes in the hosting environment. Never commit their values.

The health endpoint returns UP after the seeders complete. To test a disposable instance, run `python3 deploy/smoke.py https://your-demo-host`. This creates two test users, books a seat for the current India date, checks duplicate and ownership errors and cancels the booking. It requires the original sample data.
