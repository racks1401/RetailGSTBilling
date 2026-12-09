# RetailGSTBilling

Inventory and Indian GST billing for small retail stores. Track stock by batch and expiry, create and print tax invoices, issue credit notes for returns, and export monthly GSTR-1 and HSN summaries as CSV or JSON.

## Screenshots

The screenshots use the sample store bundled with the app.

<table>
  <tr>
    <td width="50%"><strong>Store overview</strong><br><img src="docs/screenshots/dashboard.png" width="100%" alt="Dashboard with stock alerts and recent invoices"></td>
    <td width="50%"><strong>Products and stock</strong><br><img src="docs/screenshots/products.png" width="100%" alt="Product catalog with GST slabs, stock balances and restock actions"></td>
  </tr>
  <tr>
    <td width="50%"><strong>Customers</strong><br><img src="docs/screenshots/customers.png" width="100%" alt="Customer directory with billing states and GSTIN"></td>
    <td width="50%"><strong>Invoice builder</strong><br><img src="docs/screenshots/invoice-builder.png" width="100%" alt="Two-item invoice with a discount and live tax totals"></td>
  </tr>
  <tr>
    <td width="50%"><strong>Tax invoice</strong><br><img src="docs/screenshots/tax-invoice.png" width="100%" alt="Finalized tax invoice with line-level taxes and a print action"></td>
    <td width="50%"><strong>Monthly GST reports</strong><br><img src="docs/screenshots/gst-reports.png" width="100%" alt="GSTR-1 and HSN summaries with CSV and JSON downloads"></td>
  </tr>
</table>

## Run locally

Install JDK 21. From the project root, build and run the app in Windows Command Prompt.

```cmd
.\gradlew.bat test bootJar
java -jar build\libs\retail-gst-billing.jar --server.address=127.0.0.1
```

Open <http://localhost:8080>. On macOS or Linux, use `./gradlew test bootJar` and `java -jar build/libs/retail-gst-billing.jar --server.address=127.0.0.1`. After the JAR is built, rerun the Java command to start the app without Gradle or dependency downloads. Keep the terminal open while using it and press `Ctrl+C` to stop it.

The default H2 profile saves data under `data/`. On first startup, the app seeds a sample store with 12 products, five customers and four invoices. The demo accounts are `admin` / `RetailDemoAdmin` and `staff` / `RetailDemoStaff`. Set `APP_SEED_ADMIN_PASSWORD` and `APP_SEED_STAFF_PASSWORD` before first startup to choose different passwords.

For PostgreSQL 16, create a database and set `SPRING_PROFILES_ACTIVE=postgres`, `POSTGRES_URL`, `POSTGRES_USER` and `POSTGRES_PASSWORD`. Set `MAVEN_MIRROR_URL` if you use an internal Maven mirror. Once Gradle dependencies are cached, the build also works with `--offline`.

## Architecture

```mermaid
flowchart LR
    Browser["Browser<br/>Thymeleaf, CSS and JavaScript"] --> Security["Spring Security<br/>Session login and CSRF"]
    Security --> MVC["Spring MVC controllers"]
    MVC --> Services["Billing, inventory and reporting services"]
    MVC --> Jpa["Spring Data JPA repositories"]
    Services --> Jpa
    Services --> SQL["JdbcTemplate reporting queries"]
    Jpa --> DB[("H2 or PostgreSQL")]
    SQL --> DB
```

- `controller/` serves the pages and handles form submissions, invoice printing and export downloads. The templates and local assets live under `src/main/resources`.
- `service/` calculates GST and applies discounts and round-off on the server. Finalizing an invoice saves the invoice, allocates unexpired stock by earliest expiry and records stock movements in one transaction.
- `model/` and `repository/` store invoice item snapshots, batch allocations, stock movements and credit notes. Returns restore the original allocations and limit the quantity credited across all returns on a line.
- Monthly reporting aggregates finalized sales and credit notes by transaction month for B2B, B2C and HSN. The same report feeds the preview, CSV and JSON.

## Tests

Run `./gradlew test` or `.\gradlew.bat test` on Windows. The suite covers GST calculations, inventory, returns, export reconciliation and MVC checkout.

For the Chromium checkout test, build the JAR, install Node.js, Playwright and Chromium, then run `node src/test/browser/checkout.cjs`. Set `CHROMIUM_PATH` to use an existing Chromium executable. The browser test starts an isolated demo store.
