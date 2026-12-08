# RetailGSTBilling

Retail inventory and Indian GST billing for small stores.

## Run locally

Install JDK 21 and run `./gradlew bootRun` (`.\gradlew.bat bootRun` on Windows). Open <http://localhost:8080>. The default profile stores data in H2 under `data/`.

For PostgreSQL 16, create a database and set `SPRING_PROFILES_ACTIVE=postgres`, `POSTGRES_URL`, `POSTGRES_USER`, and `POSTGRES_PASSWORD` before starting the app.

Set `MAVEN_MIRROR_URL` if you use an internal Maven mirror.

## Test

Run `./gradlew test` (`.\gradlew.bat test` on Windows).
