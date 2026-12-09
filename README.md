# RetailGSTBilling

Retail inventory and Indian GST billing for small stores. Create and print tax invoices, receive expiry-tracked batches, issue credit notes and export monthly GST summaries as CSV or JSON.

## Run locally

Install JDK 21 and run `./gradlew bootRun` (`.\gradlew.bat bootRun` on Windows). Open <http://localhost:8080>. The default profile stores data in H2 under `data/`.

On first startup, the app creates a sample store with 12 products, five customers and four invoices. Demo sign-ins are `admin` / `RetailDemoAdmin` and `staff` / `RetailDemoStaff`. To choose passwords, set `APP_SEED_ADMIN_PASSWORD` and `APP_SEED_STAFF_PASSWORD` before the first run.

For PostgreSQL 16, create a database and set `SPRING_PROFILES_ACTIVE=postgres`, `POSTGRES_URL`, `POSTGRES_USER`, and `POSTGRES_PASSWORD` before starting the app.

Set `MAVEN_MIRROR_URL` if you use an internal Maven mirror.

To run the packaged app, use `./gradlew clean test bootJar`, then `java -jar build/libs/retail-gst-billing.jar`. Once Gradle and its dependencies are cached, builds also work with `--offline`.

Invoices consume the batches that expire first. Open an invoice to record a return, or use Reports for the monthly GSTR-1 and HSN summaries.

## Test

Run `./gradlew test` (`.\gradlew.bat test` on Windows).

For the browser checkout test, build with `./gradlew bootJar`. With Node.js, Playwright and Chromium installed, run `node src/test/browser/checkout.cjs`. Set `CHROMIUM_PATH` to use an existing Chromium executable. The test starts its own temporary store.
